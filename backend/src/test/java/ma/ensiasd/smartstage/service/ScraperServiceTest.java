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
        };

        RefreshResult result = scraper.rafraichirOffres();
        assertEquals("SECOURS", result.getMode());
        assertTrue(result.getAjoutees() >= 30 && result.getAjoutees() <= 50);
        assertEquals(40, result.getTotalEnBase());
        assertEquals(2, result.getAvertissements().size());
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
