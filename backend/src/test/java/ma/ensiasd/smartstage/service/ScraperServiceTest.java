package ma.ensiasd.smartstage.service;

import ma.ensiasd.smartstage.dto.RefreshResult;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.repository.OffreStageRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScraperServiceTest {

    @Test
    void parseStagiairesMaSurPageHtmlSauvegardee() throws IOException {
        Document doc = loadSavedHtml("/scraper/stagiaires-ma-sample.html", "https://www.stagiaires.ma");
        ScraperService scraper = new ScraperService();

        List<OffreStage> offres = scraper.parseStagiairesMa(doc, "https://www.stagiaires.ma");

        assertEquals(4, offres.size());

        OffreStage first = offres.get(0);
        assertEquals("Stage PFE Développeur Backend Java / Spring Boot", first.getTitre());
        assertEquals("Atlas FinTech", first.getEntreprise());
        assertEquals("Casablanca", first.getVille());
        assertEquals("https://www.stagiaires.ma/offre/stage-dev-java-spring-casablanca-101", first.getUrlUnique());
        assertEquals("recrutement@atlasfintech.ma", first.getEmailContact());
        assertEquals("stagiaires.ma", first.getSource());

        OffreStage second = offres.get(1);
        assertEquals("NovaData Maroc", second.getEntreprise());
        assertEquals("Rabat", second.getVille());
        assertEquals("talent.ia@novadata.ma", second.getEmailContact());

        OffreStage fourth = offres.get(3);
        assertEquals("Entreprise non précisée", fourth.getEntreprise());
        assertNull(fourth.getEmailContact());
    }

    @Test
    void parseEmploiStageSurPageHtmlSauvegardee() throws IOException {
        Document doc = loadSavedHtml("/scraper/emploi-ma-sample.html", "https://www.emploi.ma");
        ScraperService scraper = new ScraperService();

        List<OffreStage> offres = scraper.parseEmploiStage(doc, "https://www.emploi.ma");

        assertEquals(2, offres.size());

        OffreStage first = offres.get(0);
        assertEquals("Stage Ingénieur DevOps Linux & Docker", first.getTitre());
        assertEquals("CloudMaghreb", first.getEntreprise());
        assertEquals("Tanger", first.getVille());
        assertEquals("https://www.emploi.ma/offre-emploi-maroc/stage-devops-cloud-201", first.getUrlUnique());
        assertEquals("careers-it@cloudmaghreb.ma", first.getEmailContact());
        assertEquals("emploi-stage", first.getSource());

        OffreStage second = offres.get(1);
        assertEquals("secops@secguard.ma", second.getEmailContact());
    }

    @Test
    void findEmailByRegexIgnoreImagesEtExtraitValide() {
        assertEquals("rh@exemple.ma",
                ScraperService.findEmailByRegex("Image logo@exemple.png - Contact : RH@Exemple.ma pour postuler."));
        assertNull(ScraperService.findEmailByRegex("Aucune adresse ici, juste icon@2x.jpg"));
        assertNull(ScraperService.findEmailByRegex("   "));
    }

    @Test
    void rafraichirOffresDedoublonneParUrlUnique() throws IOException {
        InMemoryOffreRepo repo = new InMemoryOffreRepo();
        Document doc1 = loadSavedHtml("/scraper/stagiaires-ma-sample.html", "https://www.stagiaires.ma");
        Document doc2 = loadSavedHtml("/scraper/emploi-ma-sample.html", "https://www.emploi.ma");

        ScraperService scraper = new ScraperService(repo) {
            @Override
            protected Document fetchDocument(String url) {
                return url.contains("stagiaires.ma") ? doc1 : doc2;
            }

            @Override
            protected String fetchJson(String url) {
                return "{\"data\":[],\"jobs\":[]}";
            }
        };

        RefreshResult firstRun = scraper.rafraichirOffres();
        assertEquals("SCRAPING", firstRun.getMode());
        // 4 cartes dans doc1 (dont 1 doublon) + 2 dans doc2 = 5 uniques
        assertEquals(5, firstRun.getAjoutees());
        assertEquals(1, firstRun.getIgnoreesDoublons());
        assertEquals(5, firstRun.getTotalEnBase());

        // Deuxième passage : toutes les URLs scrapées existent déjà -> bascule secours (40 offres)
        RefreshResult secondRun = scraper.rafraichirOffres();
        assertEquals("MIXTE", secondRun.getMode());
        assertEquals(40, secondRun.getAjoutees());
        assertEquals(6, secondRun.getIgnoreesDoublons());
        assertEquals(45, secondRun.getTotalEnBase());
    }

    @Test
    void rafraichirOffresBasculeSurSecoursEnCasDePanneReseau() {
        InMemoryOffreRepo repo = new InMemoryOffreRepo();
        ScraperService scraper = new ScraperService(repo) {
            @Override
            protected Document fetchDocument(String url) throws IOException {
                throw new IOException("Réseau indisponible simulé");
            }

            @Override
            protected String fetchJson(String url) throws IOException {
                throw new IOException("Réseau indisponible simulé");
            }
        };

        RefreshResult result = scraper.rafraichirOffres();
        assertEquals("SECOURS", result.getMode());
        assertTrue(result.getAjoutees() >= 30 && result.getAjoutees() <= 50);
        assertEquals(40, result.getTotalEnBase());
        // 6 sources actives (dreamjob.ma est désactivée par défaut)
        assertEquals(6, result.getAvertissements().size());
    }

    @Test
    void parseLesApiInternationalesEtNeGardeQueLesStages() {
        ScraperService scraper = new ScraperService();
        String arbeitnow = "{\"data\":[{\"title\":\"Software Intern\",\"company_name\":\"A\",\"url\":\"https://a.example/1\","
                + "\"location\":\"Berlin\",\"description\":\"&lt;p&gt;Java. rh@a.example&lt;/p&gt;\"},"
                + "{\"title\":\"Senior International Manager\",\"url\":\"https://a.example/2\"}]}";
        List<OffreStage> offres = scraper.parseArbeitnow(arbeitnow, true);
        assertEquals(1, offres.size());
        assertEquals("Java. rh@a.example", offres.get(0).getDescription());
        assertEquals("rh@a.example", offres.get(0).getEmailContact());
        assertEquals(2, scraper.parseArbeitnow(arbeitnow, false).size());

        String remotive = "{\"jobs\":[{\"title\":\"Backend Developer\",\"job_type\":\"internship\","
                + "\"company_name\":\"B\",\"url\":\"https://b.example/1\",\"description\":\"<p>Go</p>\"}]}";
        assertEquals("remotive", scraper.parseRemotive(remotive, true).get(0).getSource());
    }

    @Test
    void parseLesPortailsMarocains() {
        ScraperService scraper = new ScraperService();
        // Extraits reconstitués d'après le contenu des pages, pas des copies du HTML réel.
        Document rekrute = Jsoup.parse("<ul><li><a href='/x-emploi-recrutement-1.html'><img alt='Novec'></a>"
                + "<h2><a href='/offre-emploi-stage-pfe-1.html'>Stage PFE Data | Rabat (Maroc)</a></h2></li>"
                + "<li><h2><a href='/offre-emploi-ingenieur-2.html'>Ingénieur | Rabat (Maroc)</a></h2>stage</li></ul>",
                "https://www.rekrute.com/");
        List<OffreStage> offres = scraper.parseRekrute(rekrute, rekrute.baseUri());
        assertEquals(1, offres.size());
        assertEquals("Stage PFE Data", offres.get(0).getTitre());
        assertEquals("Rabat", offres.get(0).getVille());
        assertEquals("Novec", offres.get(0).getEntreprise());

        Document annonces = Jsoup.parse("<ul><li><a title='Stagiaire web' "
                + "href='categorie/309/Offres-emploi/annonce/1/s.html'>Stagiaire web Agadir rh@c.ma</a></li></ul>",
                "https://www.marocannonces.com/");
        OffreStage offre = scraper.parseMarocAnnonces(annonces, annonces.baseUri()).get(0);
        assertEquals("Agadir", offre.getVille());
        assertEquals("rh@c.ma", offre.getEmailContact());

        Document dream = Jsoup.parse("<article><h2><a href='/s1'>Stage développeur</a></h2><p>PHP</p></article>",
                "https://www.dreamjob.ma/");
        assertEquals(1, scraper.parseDreamjob(dream, dream.baseUri()).size());
    }

    private static Document loadSavedHtml(String resourcePath, String baseUri) throws IOException {
        try (InputStream is = ScraperServiceTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Fichier HTML sauvegardé introuvable : " + resourcePath);
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return Jsoup.parse(html, baseUri);
        }
    }

    private static class InMemoryOffreRepo extends OffreStageRepository {
        private final Map<String, OffreStage> byUrl = new LinkedHashMap<>();

        @Override
        public boolean existsByUrlUnique(String urlUnique) {
            return urlUnique != null && byUrl.containsKey(urlUnique.trim());
        }

        @Override
        public OffreStage save(OffreStage offre) {
            byUrl.put(offre.getUrlUnique(), offre);
            return offre;
        }

        @Override
        public long countAll() {
            return byUrl.size();
        }

        @Override
        public List<OffreStage> findAllOrderByDateDesc() {
            return new ArrayList<>(byUrl.values());
        }
    }
}
