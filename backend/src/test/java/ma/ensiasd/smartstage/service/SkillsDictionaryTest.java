package ma.ensiasd.smartstage.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillsDictionaryTest {

    private final SkillsDictionary dictionary = new SkillsDictionary();

    @Test
    void contientAuMoinsCinquanteCompetencesAvecCategorieEtPoids() {
        List<SkillsDictionary.SkillDefinition> all = dictionary.getAllSkills();
        assertTrue(all.size() >= 50, "Attendu au moins 50 compétences, trouvé : " + all.size());
        for (SkillsDictionary.SkillDefinition def : all) {
            assertNotNull(def.getNom());
            assertFalse(def.getNom().isBlank());
            assertNotNull(def.getCategorie());
            assertFalse(def.getCategorie().isBlank());
            assertTrue(def.getPoids() >= 1 && def.getPoids() <= 5);
        }
    }

    @Test
    void extraitSynonymesEtNormaliseCasseEtAccents() {
        String text = "Expérience avec SpringBoot, Postgres, K8s, JS, IA générative et Docker Compose.";
        Set<String> extracted = dictionary.extractSkills(text);

        assertTrue(extracted.contains("Spring Boot"));
        assertTrue(extracted.contains("PostgreSQL"));
        assertTrue(extracted.contains("Kubernetes"));
        assertTrue(extracted.contains("JavaScript"));
        assertTrue(extracted.contains("NLP"));
        assertTrue(extracted.contains("Docker"));
    }

    @Test
    void respecteLimitesDeMotsSansFauxPositifs() {
        String text = "Développement avec Google Cloud Platform et Django.";
        Set<String> extracted = dictionary.extractSkills(text);

        assertTrue(extracted.contains("GCP"));
        assertTrue(extracted.contains("Django"));
        assertFalse(extracted.contains("Go"), "Go ne doit pas matcher Google ou Django");
    }

    @Test
    void parseStoredSkillsNormaliseVersNomsCanoniques() {
        Set<String> parsed = dictionary.parseStoredSkills("springboot, postgres, CustomSkill, k8s");
        assertTrue(parsed.contains("Spring Boot"));
        assertTrue(parsed.contains("PostgreSQL"));
        assertTrue(parsed.contains("Kubernetes"));
        assertTrue(parsed.contains("CustomSkill"));
    }
}
