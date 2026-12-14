package ma.ensiasd.smartstage.service;

import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
