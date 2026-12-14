package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.dto.RefreshResult;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.repository.OffreStageRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Collecte d'offres de stage par scraping HTML statique (Jsoup) sur deux portails,
 * extraction de l'email de contact par regex, dédoublonnage par urlUnique et secours démo JSON.
 */
@ApplicationScoped
public class ScraperService {

    private static final Logger LOGGER = Logger.getLogger(ScraperService.class.getName());
    private static final int TIMEOUT_MS = 8_000;
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; SmartStageBot/1.0)";
    private static final String SECOURS_RESOURCE = "/offres-secours.json";

    private static final String DEFAULT_SOURCE_1 = "https://www.stagiaires.ma/offres-de-stages";
    private static final String DEFAULT_SOURCE_2 = "https://www.emploi.ma/recherche-jobs-maroc?f%5B0%5D=im_field_offre_type_contrat%3A12";

    static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    @Inject
    private OffreStageRepository offreStageRepository;

    public ScraperService() {
    }

    public ScraperService(OffreStageRepository offreStageRepository) {
        this.offreStageRepository = offreStageRepository;
    }

    /** DTO interne pour la désérialisation JSON-B du fichier de secours. */
    public static class SecoursOffreItem {
        private String titre;
        private String entreprise;
        private String ville;
        private String description;
        private String urlUnique;
        private String emailContact;
        private String source;

        public SecoursOffreItem() {
        }

        public String getTitre() {
            return titre;
        }

        public void setTitre(String titre) {
            this.titre = titre;
        }

        public String getEntreprise() {
            return entreprise;
        }

        public void setEntreprise(String entreprise) {
            this.entreprise = entreprise;
        }

        public String getVille() {
            return ville;
        }

        public void setVille(String ville) {
            this.ville = ville;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getUrlUnique() {
            return urlUnique;
        }

        public void setUrlUnique(String urlUnique) {
            this.urlUnique = urlUnique;
        }

        public String getEmailContact() {
            return emailContact;
        }

        public void setEmailContact(String emailContact) {
            this.emailContact = emailContact;
        }

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }
    }

    /**
     * Lance le scraping des deux sources configurées ; si aucune nouvelle offre n'est collectée
     * en ligne (réseau indisponible ou structure modifiée), charge les offres de secours pour la démo.
     */
    @Transactional
    public RefreshResult rafraichirOffres() {
        List<OffreStage> scraped = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        String url1 = resolveUrl("SCRAPER_SOURCE_1_URL", DEFAULT_SOURCE_1);
        String url2 = resolveUrl("SCRAPER_SOURCE_2_URL", DEFAULT_SOURCE_2);

        if (url1 != null && !url1.isBlank()) {
            try {
                Document doc = fetchDocument(url1);
                scraped.addAll(parseStagiairesMa(doc, url1));
            } catch (IOException e) {
                warnings.add("Source 1 inaccessible (" + url1 + ") : " + e.getMessage());
                LOGGER.log(Level.INFO, "Scraping source 1 ignoré : {0}", e.getMessage());
            }
        }

        if (url2 != null && !url2.isBlank()) {
            try {
                Document doc = fetchDocument(url2);
                scraped.addAll(parseEmploiStage(doc, url2));
            } catch (IOException e) {
                warnings.add("Source 2 inaccessible (" + url2 + ") : " + e.getMessage());
                LOGGER.log(Level.INFO, "Scraping source 2 ignoré : {0}", e.getMessage());
            }
        }

        SaveStats scrapingStats = saveWithoutDuplicates(scraped);
        String mode = "SCRAPING";

        if (scrapingStats.added == 0) {
            List<OffreStage> fallback = loadSecoursOffres();
            SaveStats fallbackStats = saveWithoutDuplicates(fallback);
            mode = scraped.isEmpty() ? "SECOURS" : "MIXTE";
            RefreshResult result = new RefreshResult();
            result.setAjoutees(fallbackStats.added);
            result.setIgnoreesDoublons(scrapingStats.duplicates + fallbackStats.duplicates);
            result.setTotalEnBase(offreStageRepository.countAll());
            result.setMode(mode);
            result.setAvertissements(warnings);
            result.setMessage(fallbackStats.added > 0
                    ? fallbackStats.added + " offres chargées depuis le jeu de secours."
                    : "Aucune nouvelle offre ajoutée (toutes les offres existantes sont déjà en base).");
            return result;
        }

        RefreshResult result = new RefreshResult();
        result.setAjoutees(scrapingStats.added);
        result.setIgnoreesDoublons(scrapingStats.duplicates);
        result.setTotalEnBase(offreStageRepository.countAll());
        result.setMode(mode);
        result.setAvertissements(warnings);
        result.setMessage(scrapingStats.added + " nouvelles offres collectées par scraping.");
        return result;
    }

    /** Charge uniquement le fichier de secours (utilisé au démarrage si la base est vide). */
    @Transactional
    public RefreshResult chargerOffresSecours() {
        List<OffreStage> fallback = loadSecoursOffres();
        SaveStats stats = saveWithoutDuplicates(fallback);
        RefreshResult result = new RefreshResult();
        result.setAjoutees(stats.added);
        result.setIgnoreesDoublons(stats.duplicates);
        result.setTotalEnBase(offreStageRepository.countAll());
        result.setMode("SECOURS");
        result.setMessage(stats.added + " offres de secours initialisées.");
        return result;
    }

    /**
     * Parseur Jsoup pour le site statique 1 (format cartes de type stagiaires.ma).
     */
    public List<OffreStage> parseStagiairesMa(Document doc, String baseUrl) {
        List<OffreStage> offres = new ArrayList<>();
        if (doc == null) {
            return offres;
        }
        Elements cards = doc.select("article.offre-card, div.offer-item, div.stage-card, article.job-card");
        for (Element card : cards) {
            String titre = firstNonBlankText(card, "h2 a, h3 a, .offre-titre, .job-title, h2, h3");
            String entreprise = firstNonBlankText(card, ".entreprise, .company, .societe");
            String ville = firstNonBlankText(card, ".ville, .location, .city");
            String description = firstNonBlankText(card, ".description, .offre-description, p.resume, p");
            String urlUnique = extractLinkUrl(card, "h2 a[href], h3 a[href], a.offre-lien[href], a[href]", baseUrl);

            if (titre == null || urlUnique == null) {
                continue;
            }
            if (entreprise == null) {
                entreprise = "Entreprise non précisée";
            }

            OffreStage offre = new OffreStage();
            offre.setTitre(truncate(titre, 200));
            offre.setEntreprise(truncate(entreprise, 150));
            offre.setVille(ville != null ? truncate(ville, 100) : null);
            offre.setDescription(description);
            offre.setUrlUnique(truncate(urlUnique, 500));
            offre.setEmailContact(extractEmail(card, description));
            offre.setSource("stagiaires.ma");
            offre.setDatePublication(LocalDateTime.now());
            offres.add(offre);
        }
        return offres;
    }

    /**
     * Parseur Jsoup pour le site statique 2 (format liste / tableau de type emploi.ma / emploi-stage).
     */
    public List<OffreStage> parseEmploiStage(Document doc, String baseUrl) {
        List<OffreStage> offres = new ArrayList<>();
        if (doc == null) {
            return offres;
        }
        Elements items = doc.select(".job-description-wrapper, .listing-offre, .offre-row, tr.offre");
        for (Element item : items) {
            String titre = firstNonBlankText(item, "h5 a, .offre-intitule a, .job-title a, td.titre a, h4, h5");
            String entreprise = firstNonBlankText(item, ".job-recruiter a, .recruiter, .entreprise-nom, td.entreprise");
            String ville = firstNonBlankText(item, ".region, .ville-offre, .location, td.ville");
            String description = firstNonBlankText(item, ".search-description, .offre-resume, .description, td.description, p");
            String urlUnique = extractLinkUrl(item, "h5 a[href], .offre-intitule a[href], .job-title a[href], td.titre a[href], a[href]", baseUrl);

            if (titre == null || urlUnique == null) {
                continue;
            }
            if (entreprise == null) {
                entreprise = "Entreprise non précisée";
            }

            OffreStage offre = new OffreStage();
            offre.setTitre(truncate(titre, 200));
            offre.setEntreprise(truncate(entreprise, 150));
            offre.setVille(ville != null ? truncate(ville, 100) : null);
            offre.setDescription(description);
            offre.setUrlUnique(truncate(urlUnique, 500));
            offre.setEmailContact(extractEmail(item, description));
            offre.setSource("emploi-stage");
            offre.setDatePublication(LocalDateTime.now());
            offres.add(offre);
        }
        return offres;
    }

    /** Extrait l'email de contact depuis un lien mailto: ou par regex dans le texte du bloc/description. */
    public static String extractEmail(Element container, String fallbackText) {
        if (container != null) {
            Element mailto = container.selectFirst("a[href^=mailto:]");
            if (mailto != null) {
                String href = mailto.attr("href");
                String raw = href.substring("mailto:".length());
                int queryIdx = raw.indexOf('?');
                if (queryIdx >= 0) {
                    raw = raw.substring(0, queryIdx);
                }
                String matched = findEmailByRegex(raw);
                if (matched != null) {
                    return matched;
                }
            }
            String cardMatch = findEmailByRegex(container.text());
            if (cardMatch != null) {
                return cardMatch;
            }
        }
        return findEmailByRegex(fallbackText);
    }

    /** Recherche un email valide via regex dans une chaîne libre. */
    public static String findEmailByRegex(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = EMAIL_PATTERN.matcher(text);
        while (matcher.find()) {
            String candidate = matcher.group().trim().toLowerCase(Locale.ROOT);
            if (!candidate.endsWith(".png") && !candidate.endsWith(".jpg")
                    && !candidate.endsWith(".jpeg") && !candidate.endsWith(".svg")) {
                return truncate(candidate, 180);
            }
        }
        return null;
    }

    List<OffreStage> loadSecoursOffres() {
        List<OffreStage> result = new ArrayList<>();
        try (InputStream is = ScraperService.class.getResourceAsStream(SECOURS_RESOURCE)) {
            if (is == null) {
                LOGGER.warning("Ressource de secours introuvable : " + SECOURS_RESOURCE);
                return result;
            }
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            try (Jsonb jsonb = JsonbBuilder.create()) {
                SecoursOffreItem[] items = jsonb.fromJson(json, SecoursOffreItem[].class);
                if (items != null) {
                    LocalDateTime baseDate = LocalDateTime.now();
                    for (int i = 0; i < items.length; i++) {
                        SecoursOffreItem item = items[i];
                        if (item.getTitre() == null || item.getTitre().isBlank()
                                || item.getUrlUnique() == null || item.getUrlUnique().isBlank()) {
                            continue;
                        }
                        OffreStage offre = new OffreStage();
                        offre.setTitre(truncate(item.getTitre().trim(), 200));
                        offre.setEntreprise(item.getEntreprise() != null && !item.getEntreprise().isBlank()
                                ? truncate(item.getEntreprise().trim(), 150)
                                : "Entreprise non précisée");
                        offre.setVille(item.getVille() != null && !item.getVille().isBlank()
                                ? truncate(item.getVille().trim(), 100)
                                : null);
                        offre.setDescription(item.getDescription());
                        offre.setUrlUnique(truncate(item.getUrlUnique().trim(), 500));
                        offre.setEmailContact(item.getEmailContact() != null
                                ? findEmailByRegex(item.getEmailContact())
                                : findEmailByRegex(item.getDescription()));
                        offre.setSource(item.getSource() != null && !item.getSource().isBlank()
                                ? truncate(item.getSource().trim(), 50)
                                : "secours-demo");
                        offre.setDatePublication(baseDate.minusHours(i));
                        result.add(offre);
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Erreur lors de la lecture du fichier de secours", e);
        }
        return result;
    }

    protected Document fetchDocument(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MS)
                .followRedirects(true)
                .get();
    }

    private SaveStats saveWithoutDuplicates(List<OffreStage> candidates) {
        int added = 0;
        int duplicates = 0;
        Set<String> seenInBatch = new HashSet<>();

        for (OffreStage candidate : candidates) {
            if (candidate == null || candidate.getUrlUnique() == null || candidate.getUrlUnique().isBlank()) {
                continue;
            }
            String url = candidate.getUrlUnique().trim();
            candidate.setUrlUnique(url);

            if (!seenInBatch.add(url) || offreStageRepository.existsByUrlUnique(url)) {
                duplicates++;
                continue;
            }
            offreStageRepository.save(candidate);
            added++;
        }
        return new SaveStats(added, duplicates);
    }

    private static String resolveUrl(String envVar, String defaultUrl) {
        String configured = System.getenv(envVar);
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        return defaultUrl;
    }

    private static String firstNonBlankText(Element root, String cssQuery) {
        Elements elements = root.select(cssQuery);
        for (Element el : elements) {
            String text = el.text();
            if (text != null && !text.isBlank()) {
                return text.trim();
            }
        }
        return null;
    }

    private static String extractLinkUrl(Element root, String cssQuery, String baseUrl) {
        Elements links = root.select(cssQuery);
        for (Element link : links) {
            String href = link.attr("href");
            if (href == null || href.isBlank() || href.startsWith("mailto:") || href.startsWith("#")) {
                continue;
            }
            String abs = link.absUrl("href");
            if (abs != null && !abs.isBlank()) {
                return abs.trim();
            }
            if (baseUrl != null && !baseUrl.isBlank() && href.startsWith("/")) {
                return baseUrl.replaceAll("/+$", "") + href;
            }
            return href.trim();
        }
        return null;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLen ? trimmed : trimmed.substring(0, maxLen);
    }

    private record SaveStats(int added, int duplicates) {
    }
}
