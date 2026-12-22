package ma.ensiasd.smartstage.service;

import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import com.sun.net.httpserver.HttpServer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CvServiceTest {

    @Test
    void extraitTexteEmailFiliereNiveauEtCompetencesDepuisPdf() throws IOException {
        byte[] pdfBytes = createSampleCvPdf(
                "Amina Benali - amina.benali@ensiasd.ma",
                "Cycle d'Ingenieur Bac+5 - Filiere Genie Logiciel",
                "Competences : Java 17, Spring Boot, React, PostgreSQL, Docker, Git"
        );

        Etudiant etudiant = new Etudiant();
        etudiant.setEmail("compte@ensiasd.ma");

        EtudiantRepository etuRepo = new EtudiantRepository() {
            @Override
            public Optional<Etudiant> findById(Long id) {
                return Optional.of(etudiant);
            }
        };
        ProfilVirtuelRepository profilRepo = new ProfilVirtuelRepository() {
            @Override
            public Optional<ProfilVirtuel> findByEtudiantId(Long etudiantId) {
                return Optional.empty();
            }

            @Override
            public ProfilVirtuel save(ProfilVirtuel profil) {
                return profil;
            }
        };

        CvService cvService = new CvService(new SkillsDictionary(), etuRepo, profilRepo);
        ProfilVirtuel profil = cvService.analyserEtSauvegarderCv(1L, pdfBytes, "cv-amina.pdf");

        assertEquals("amina.benali@ensiasd.ma", profil.getEmailExtrait());
        assertEquals("Bac+5 (Cycle Ingénieur)", profil.getNiveauEtudes());
        assertEquals("Génie Logiciel", profil.getFiliere());
        assertTrue(profil.getCompetences().contains("Java"));
        assertTrue(profil.getCompetences().contains("Spring Boot"));
        assertTrue(profil.getCompetences().contains("React"));
        assertTrue(profil.getCompetences().contains("Docker"));
    }

    @Test
    void rejetteFichierNonPdfEtFichierTropVolumineux() {
        CvService cvService = new CvService();

        assertThrows(IllegalArgumentException.class,
                () -> cvService.analyserEtSauvegarderCv(1L, "not a pdf".getBytes(), "cv.txt"));

        byte[] oversized = new byte[CvService.MAX_FILE_SIZE_BYTES + 10];
        System.arraycopy("%PDF-".getBytes(), 0, oversized, 0, 5);
        assertThrows(IllegalArgumentException.class,
                () -> cvService.analyserEtSauvegarderCv(1L, oversized, "big.pdf"));
    }

    @Test
    void geminiEstPrioritaireEtNormaliseLesCompetences() throws IOException {
        ProfilVirtuel profil = analyser(new CvGeminiService() {
            @Override
            public boolean estConfigure() {
                return true;
            }

            @Override
            public Analyse analyser(byte[] pdf) {
                return new Analyse("Data Science", "Bac+4", "IA@Exemple.ma",
                        "springboot, postgres", "Texte lu par Gemini");
            }
        });

        assertEquals("Data Science", profil.getFiliere());
        assertEquals("Bac+4", profil.getNiveauEtudes());
        assertEquals("ia@exemple.ma", profil.getEmailExtrait());
        assertEquals("Spring Boot, PostgreSQL", profil.getCompetences());
        assertEquals("Texte lu par Gemini", profil.getTexteBrutCv());
    }

    @Test
    void repliSurPdfBoxQuandGeminiEchoue() throws IOException {
        ProfilVirtuel profil = analyser(new CvGeminiService() {
            @Override
            public boolean estConfigure() {
                return true;
            }

            @Override
            public Analyse analyser(byte[] pdf) throws IOException {
                throw new IOException("Panne Gemini simulee");
            }
        });

        assertEquals("Génie Logiciel", profil.getFiliere());
        assertTrue(profil.getCompetences().contains("Docker"));
    }

    @Test
    void rejetteUneReponseGeminiInvalide() {
        assertThrows(IOException.class, () -> CvGeminiService.lireReponse("pas du json"));
        assertThrows(IOException.class, () -> CvGeminiService.lireReponse(
                "{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"text\":\"{oups\"}]}}]}"));
    }

    @Test
    void envoieLePdfEnBase64EtLitLeJsonDeGemini() throws Exception {
        String reponse = "{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"text\":"
                + "\"{\\\"filiere\\\":\\\"Cloud\\\",\\\"competences\\\":\\\"Docker\\\"}\"}]}}]}";
        StringBuilder recu = new StringBuilder();
        HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/", echange -> {
            recu.append(echange.getRequestHeaders().getFirst("x-goog-api-key"))
                    .append(new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] corps = reponse.getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(200, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        serveur.start();
        try {
            CvGeminiService gemini = new CvGeminiService() {
                @Override
                String cleApi() {
                    return "cle-test";
                }

                @Override
                String urlBase() {
                    return "http://127.0.0.1:" + serveur.getAddress().getPort();
                }
            };

            CvGeminiService.Analyse analyse = gemini.analyser("%PDF-x".getBytes(StandardCharsets.UTF_8));

            assertEquals("Cloud", analyse.filiere());
            assertEquals("Docker", analyse.competences());
            assertEquals("", analyse.emailExtrait());
            assertTrue(recu.toString().startsWith("cle-test"));
            assertTrue(recu.toString().contains("\"mime_type\":\"application/pdf\""));
            assertTrue(recu.toString().contains("JVBERi14"));
        } finally {
            serveur.stop(0);
        }
    }

    private static ProfilVirtuel analyser(CvGeminiService gemini) throws IOException {
        Etudiant etudiant = new Etudiant();
        etudiant.setEmail("compte@ensiasd.ma");
        EtudiantRepository etuRepo = new EtudiantRepository() {
            @Override
            public Optional<Etudiant> findById(Long id) {
                return Optional.of(etudiant);
            }
        };
        ProfilVirtuelRepository profilRepo = new ProfilVirtuelRepository() {
            @Override
            public Optional<ProfilVirtuel> findByEtudiantId(Long id) {
                return Optional.empty();
            }

            @Override
            public ProfilVirtuel save(ProfilVirtuel p) {
                return p;
            }
        };
        byte[] pdf = createSampleCvPdf("Filiere Genie Logiciel", "Java, Docker");
        return new CvService(new SkillsDictionary(), etuRepo, profilRepo, gemini)
                .analyserEtSauvegarderCv(1L, pdf, "cv.pdf");
    }

    private static byte[] createSampleCvPdf(String... lines) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 720);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -20);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
