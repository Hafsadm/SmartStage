package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extraction de texte PDF (PDFBox) et analyse par regex / SkillsDictionary du CV étudiant. */
@ApplicationScoped
public class CvService {

    public static final int MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;

    private static final Logger LOGGER = Logger.getLogger(CvService.class.getName());

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    private static final Pattern NIVEAU_PATTERN = Pattern.compile(
            "(?i)\\b(bac\\s*\\+\\s*[2-5]|cycle\\s+d['’]?ingenieur|ingenieur\\s+d['’]?etat|"
                    + "master\\s*[12]?|licence(?:\\s+professionnelle)?|dut|bts|deug|deust)\\b");

    private static final Map<Pattern, String> FILIERE_PATTERNS = buildFilierePatterns();

    @Inject
    private SkillsDictionary skillsDictionary;

    @Inject
    private EtudiantRepository etudiantRepository;

    @Inject
    private ProfilVirtuelRepository profilVirtuelRepository;

    @Inject
    private CvGeminiService cvGeminiService;

    public CvService() {
    }

    public CvService(
            SkillsDictionary skillsDictionary,
            EtudiantRepository etudiantRepository,
            ProfilVirtuelRepository profilVirtuelRepository) {
        this.skillsDictionary = skillsDictionary;
        this.etudiantRepository = etudiantRepository;
        this.profilVirtuelRepository = profilVirtuelRepository;
    }

    CvService(
            SkillsDictionary skillsDictionary,
            EtudiantRepository etudiantRepository,
            ProfilVirtuelRepository profilVirtuelRepository,
            CvGeminiService cvGeminiService) {
        this(skillsDictionary, etudiantRepository, profilVirtuelRepository);
        this.cvGeminiService = cvGeminiService;
    }

    // Pas de @Transactional ici : l'appel à Gemini peut durer plusieurs dizaines de secondes
    // et ne doit pas retenir une connexion JDBC. Chaque repository a sa propre transaction.
    public ProfilVirtuel analyserEtSauvegarderCv(Long etudiantId, byte[] pdfBytes, String fileName) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Le fichier CV est vide.");
        }
        if (pdfBytes.length > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Le fichier PDF dépasse la taille maximale de 5 Mo.");
        }
        if (!isPdfSignature(pdfBytes)) {
            throw new IllegalArgumentException("Seuls les fichiers PDF valides sont acceptés.");
        }
        if (fileName != null && !fileName.isBlank() && !fileName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Extension invalide : veuillez déposer un fichier .pdf.");
        }

        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new IllegalArgumentException("Étudiant introuvable."));

        CvGeminiService.Analyse ia = analyserAvecGemini(pdfBytes);

        String texte = ia != null ? ia.texteBrutCv() : "";
        if (texte.isBlank()) {
            try {
                texte = extraireTextePdf(pdfBytes);
            } catch (RuntimeException e) {
                // Gemini a lu le document mais pas PDFBox : on garde les champs de Gemini.
                if (ia == null) {
                    throw new IllegalArgumentException("Fichier PDF corrompu, protégé ou illisible.", e);
                }
            }
        }
        if (ia == null && texte.isBlank()) {
            throw new IllegalArgumentException("Aucun texte lisible dans ce PDF (CV scanné ?) et "
                    + "l'analyse par IA est indisponible. Déposez un PDF avec du texte sélectionnable "
                    + "ou complétez votre profil manuellement.");
        }

        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId)
                .orElseGet(() -> {
                    ProfilVirtuel p = new ProfilVirtuel();
                    p.setEtudiant(etudiant);
                    return p;
                });

        // Priorité aux champs de Gemini ; les regex / le dictionnaire complètent les manques.
        if (!texte.isBlank()) {
            profil.setTexteBrutCv(texte);
        }

        String email = ia != null ? extraireEmail(ia.emailExtrait()) : null;
        if (email == null) {
            email = extraireEmail(texte);
        }
        profil.setEmailExtrait(tronquer(email != null ? email : etudiant.getEmail(), 180));

        String niveau = ia != null && !ia.niveauEtudes().isBlank()
                ? ia.niveauEtudes() : extraireNiveauEtudes(texte);
        if (niveau != null) {
            profil.setNiveauEtudes(tronquer(niveau, 80));
        }

        String filiere = ia != null && !ia.filiere().isBlank()
                ? ia.filiere() : extraireFiliere(texte);
        if (filiere != null) {
            profil.setFiliere(tronquer(filiere, 150));
        }

        ensureDictionary();
        Set<String> skills = ia != null
                ? skillsDictionary.parseStoredSkills(ia.competences())
                : Set.of();
        if (skills.isEmpty()) {
            skills = skillsDictionary.extractSkills(texte);
        }
        if (!skills.isEmpty()) {
            profil.setCompetences(String.join(", ", skills));
        }

        return profilVirtuelRepository.save(profil);
    }

    /** Retourne null si Gemini n'est pas configuré ou échoue : PDFBox prend alors le relais. */
    private CvGeminiService.Analyse analyserAvecGemini(byte[] pdfBytes) {
        if (cvGeminiService == null || !cvGeminiService.estConfigure()) {
            return null;
        }
        try {
            return cvGeminiService.analyser(pdfBytes);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            // Le message n'est pas journalisé pour les RuntimeException (risque de fuite de la clé).
            LOGGER.warning("Analyse Gemini du CV impossible, repli sur PDFBox : "
                    + e.getClass().getSimpleName()
                    + (e instanceof IOException && e.getMessage() != null ? " - " + e.getMessage() : ""));
        }
        return null;
    }

    private static String tronquer(String valeur, int max) {
        return valeur.length() <= max ? valeur : valeur.substring(0, max);
    }

    public String extraireTextePdf(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            return text != null ? text.replace("\r\n", "\n").trim() : "";
        } catch (IOException e) {
            throw new IllegalArgumentException("Fichier PDF corrompu ou illisible.", e);
        }
    }

    public static String extraireEmail(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = EMAIL_PATTERN.matcher(text);
        return matcher.find() ? matcher.group().trim().toLowerCase() : null;
    }

    public static String extraireNiveauEtudes(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String norm = SkillsDictionary.normalize(text);
        Matcher matcher = NIVEAU_PATTERN.matcher(norm);
        if (!matcher.find()) {
            return null;
        }
        String raw = matcher.group(1).replaceAll("\\s+", " ").trim();
        if (raw.startsWith("bac")) {
            return raw.replace(" ", "").replace("bac+", "Bac+");
        }
        if (raw.contains("ingenieur")) {
            return "Bac+5 (Cycle Ingénieur)";
        }
        if (raw.startsWith("master")) {
            return "Bac+5 (Master)";
        }
        if (raw.startsWith("licence")) {
            return "Bac+3 (Licence)";
        }
        return raw.toUpperCase();
    }

    public static String extraireFiliere(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String norm = SkillsDictionary.normalize(text);
        for (Map.Entry<Pattern, String> entry : FILIERE_PATTERNS.entrySet()) {
            if (entry.getKey().matcher(norm).find()) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static boolean isPdfSignature(byte[] bytes) {
        if (bytes.length < 5) {
            return false;
        }
        String header = new String(bytes, 0, 5, StandardCharsets.US_ASCII);
        return "%PDF-".equals(header);
    }

    private static Map<Pattern, String> buildFilierePatterns() {
        Map<Pattern, String> map = new LinkedHashMap<>();
        map.put(Pattern.compile("\\b(genie logiciel|ingenierie logicielle|software engineering|developpement logiciel)\\b"),
                "Génie Logiciel");
        map.put(Pattern.compile("\\b(data science|science des donnees|intelligence artificielle|big data|machine learning)\\b"),
                "Data Science & Intelligence Artificielle");
        map.put(Pattern.compile("\\b(cybersecurite|securite informatique|securite des systemes|ssi)\\b"),
                "Cybersécurité");
        map.put(Pattern.compile("\\b(reseaux|telecommunications|cloud computing|devops|systemes et reseaux)\\b"),
                "Réseaux, Systèmes & Cloud");
        map.put(Pattern.compile("\\b(systemes embarques|informatique industrielle|iot|robotique)\\b"),
                "Systèmes Embarqués & IoT");
        map.put(Pattern.compile("\\b(miage|business intelligence|systemes d['’ ]information|erp)\\b"),
                "MIAGE / Systèmes d'Information & BI");
        map.put(Pattern.compile("\\b(genie informatique|informatique|sciences informatiques)\\b"),
                "Génie Informatique");
        return map;
    }

    private void ensureDictionary() {
        if (skillsDictionary == null) {
            skillsDictionary = new SkillsDictionary();
        }
    }
}
