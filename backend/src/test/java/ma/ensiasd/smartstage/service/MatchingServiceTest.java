package ma.ensiasd.smartstage.service;

import ma.ensiasd.smartstage.dto.CompetenceManquanteDto;
import ma.ensiasd.smartstage.dto.CritereScoreDto;
import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.entity.Compatibilite;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.CompatibiliteRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MatchingServiceTest {

    private final SkillsDictionary dictionary = new SkillsDictionary();
    private final MatchingService matchingService = new MatchingService(dictionary);

    @Test
    void calculScoreMulticritereEtTriCompetencesManquantesParImportance() {
        ProfilVirtuel profil = new ProfilVirtuel();
        profil.setFiliere("Génie Logiciel");
        profil.setCompetences("Java, PostgreSQL, Git");
        profil.setTexteBrutCv("Étudiant ingénieur en génie logiciel. Projets Java, REST API, PostgreSQL, Git.");

        OffreStage offre = new OffreStage();
        offre.setTitre("Stage Développeur Backend Java / Spring Boot");
        offre.setEntreprise("AtlasTech");
        offre.setDescription(
                "Développement de microservices en Java 17, Spring Boot et PostgreSQL. Maîtrise de Git et Docker exigée. "
                        + "La connaissance de Kubernetes et Ansible serait un plus.");

        OffreMatchingDto dto = matchingService.evaluerOffre(profil, offre, null);

        assertFalse(dto.isPlafonne());
        assertNotNull(dto.getScoreGlobal());
        assertNotNull(dto.getScoreCompetencesRequises());
        assertNotNull(dto.getScoreCompetencesOptionnelles());
        assertNotNull(dto.getScoreFiliere());
        assertNotNull(dto.getScoreTexte());
        assertTrue(dto.getScoreFiliere() >= 80.0);

        // Compétences présentes
        assertTrue(dto.getCompetencesPresentes().contains("Java"));
        assertTrue(dto.getCompetencesPresentes().contains("PostgreSQL"));
        assertTrue(dto.getCompetencesPresentes().contains("Git"));

        // Manquantes : requises (Spring Boot poids 5, Docker poids 5) avant optionnelles (Kubernetes 4, Ansible 3)
        List<CompetenceManquanteDto> manquantes = dto.getCompetencesManquantes();
        assertTrue(manquantes.size() >= 4);
        assertTrue(manquantes.get(0).isRequise());
        assertEquals(5, manquantes.get(0).getPoids());
        int lastRequiredIdx = -1;
        int firstOptionalIdx = Integer.MAX_VALUE;
        for (int i = 0; i < manquantes.size(); i++) {
            if (manquantes.get(i).isRequise()) {
                lastRequiredIdx = i;
            } else if (firstOptionalIdx == Integer.MAX_VALUE) {
                firstOptionalIdx = i;
            }
        }
        assertTrue(lastRequiredIdx < firstOptionalIdx, "Les requises doivent précéder les optionnelles");
    }

    @Test
    void recalculeDynamiquementLesPoidsSiCriteresAbsents() {
        ProfilVirtuel profil = new ProfilVirtuel();
        profil.setFiliere("Génie Logiciel");
        profil.setCompetences("Java, Docker");
        // Pas de texteBrutCv -> critère TEXTE_CV inactif

        OffreStage offre = new OffreStage();
        offre.setTitre("Stage Développeur Java");
        offre.setEntreprise("DevCorp");
        offre.setDescription(
                "Participation au développement d'applications backend en Java avec conteneurisation Docker "
                        + "au sein d'une équipe structurée et orientée qualité logicielle.");
        // Pas de compétences optionnelles explicites -> critère COMPETENCES_OPTIONNELLES inactif

        OffreMatchingDto dto = matchingService.evaluerOffre(profil, offre, null);

        double sumEffectiveWeights = dto.getDetailsCriteres().stream()
                .filter(CritereScoreDto::isActif)
                .mapToDouble(CritereScoreDto::getPoidsEffectif)
                .sum();
        assertEquals(100.0, sumEffectiveWeights, 0.5);

        CritereScoreDto optCrit = dto.getDetailsCriteres().stream()
                .filter(c -> "COMPETENCES_OPTIONNELLES".equals(c.getCode()))
                .findFirst().orElseThrow();
        assertFalse(optCrit.isActif());
        assertEquals(0.0, optCrit.getPoidsEffectif());
        assertTrue(dto.getScoreGlobal() > 85.0);
    }

    @Test
    void plafonneEtSignaleLesOffresTresPauvresEnInformations() {
        ProfilVirtuel profil = new ProfilVirtuel();
        profil.setFiliere("Génie Logiciel");
        profil.setCompetences("Java, React");
        profil.setTexteBrutCv("Développeur logiciel Java React");

        OffreStage offrePauvre = new OffreStage();
        offrePauvre.setTitre("Stage Développeur Logiciel");
        offrePauvre.setEntreprise("Startup X");
        offrePauvre.setDescription("Stage informatique.");

        OffreMatchingDto dto = matchingService.evaluerOffre(profil, offrePauvre, null);

        assertTrue(dto.isPlafonne());
        assertTrue(dto.getScoreGlobal() <= MatchingService.PLAFOND_OFFRE_PAUVRE);
        assertNotNull(dto.getAvertissement());
        assertTrue(dto.getAvertissement().contains("60%"));
    }

    @Test
    void sauvegardePreserveStatutDatePostulationEtLettre() {
        Etudiant etudiant = new Etudiant();
        setIdViaReflection(etudiant, 1L);

        ProfilVirtuel profil = new ProfilVirtuel();
        profil.setFiliere("Génie Logiciel");
        profil.setCompetences("Java, SQL");

        OffreStage offre = new OffreStage();
        setIdViaReflection(offre, 10L);
        offre.setTitre("Stage Java SQL");
        offre.setEntreprise("Corp");
        offre.setDescription("Stage développement Java et SQL sur architecture REST moderne avec tests unitaires.");

        Compatibilite existante = new Compatibilite();
        setIdViaReflection(existante, 99L);
        existante.setEtudiant(etudiant);
        existante.setOffreStage(offre);
        existante.setStatut("POSTULE");
        LocalDateTime datePost = LocalDateTime.of(2026, 12, 10, 14, 30);
        existante.setDatePostulation(datePost);
        existante.setLettreMotivation("Ma lettre déjà envoyée.");

        StubCompatRepo repo = new StubCompatRepo(Map.of(10L, existante));
        MatchingService serviceWithRepo = new MatchingService(dictionary, repo);

        List<OffreMatchingDto> res = serviceWithRepo.evaluerEtSauvegarderTout(etudiant, profil, List.of(offre));
        assertEquals(1, res.size());
        assertEquals("POSTULE", existante.getStatut());
        assertEquals(datePost, existante.getDatePostulation());
        assertEquals("Ma lettre déjà envoyée.", existante.getLettreMotivation());
        assertNotNull(existante.getScoreGlobal());
    }

    private static void setIdViaReflection(Object target, Long id) {
        try {
            var field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static class StubCompatRepo extends CompatibiliteRepository {
        private final Map<Long, Compatibilite> map;

        StubCompatRepo(Map<Long, Compatibilite> initial) {
            this.map = new LinkedHashMap<>(initial);
        }

        @Override
        public Map<Long, Compatibilite> findMapByEtudiantId(Long etudiantId) {
            return map;
        }

        @Override
        public Compatibilite save(Compatibilite compatibilite) {
            map.put(compatibilite.getOffreStage().getId(), compatibilite);
            return compatibilite;
        }
    }
}
