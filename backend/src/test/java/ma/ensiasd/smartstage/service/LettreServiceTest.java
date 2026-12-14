
package ma.ensiasd.smartstage.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class LettreServiceTest {

    private final LettreService lettreService =
            new LettreService();

    // 1. Verification que la lettre n'est pas vide

    @Test
    void testLettreNonVide() {

        String lettre = lettreService.genererLettreModele(
                "Ayman Belhcen",
                "Ingénierie Logicielle",
                "Java, SQL et Docker",
                "Développeur Backend Java",
                "Entreprise Test"
        );

        assertNotNull(lettre);

        assertFalse(lettre.isBlank());
    }

    // 2. Verification de la personnalisation

    @Test
    void testPersonnalisationLettre() {

        String lettre = lettreService.genererLettreModele(
                "Ayman Belhcen",
                "Ingénierie Logicielle",
                "Java, SQL et Docker",
                "Développeur Backend Java",
                "Entreprise Test"
        );

        assertTrue(lettre.contains("Ayman Belhcen"));

        assertTrue(lettre.contains("Ingénierie Logicielle"));

        assertTrue(lettre.contains("Java, SQL et Docker"));

        assertTrue(lettre.contains("Développeur Backend Java"));

        assertTrue(lettre.contains("Entreprise Test"));
    }

    // 3. Simulation d'une panne Gemini

    @Test
    void testFallbackGemini() {

        LettreService serviceSimule = new LettreService() {

            @Override
            public String genererLettreGemini(
                    String nomComplet,
                    String filiere,
                    String competences,
                    String intitule,
                    String entreprise)
                    throws IOException {

                throw new IOException("Panne Gemini simulee");
            }
        };

        String lettre = serviceSimule.genererLettre(
                "Ayman Belhcen",
                "Ingénierie Logicielle",
                "Java, SQL et Docker",
                "Développeur Backend Java",
                "Entreprise Test"
        );

        String lettreAttendue =
                lettreService.genererLettreModele(
                        "Ayman Belhcen",
                        "Ingénierie Logicielle",
                        "Java, SQL et Docker",
                        "Développeur Backend Java",
                        "Entreprise Test"
                );

        assertEquals(lettreAttendue, lettre);
    }

    // 4. Simulation d'une generation Gemini reussie

    @Test
    void testGeminiReussi() {

        LettreService serviceSimule = new LettreService() {

            @Override
            public String genererLettreGemini(
                    String nomComplet,
                    String filiere,
                    String competences,
                    String intitule,
                    String entreprise) {

                return "Lettre generee par Gemini";
            }
        };

        String lettre = serviceSimule.genererLettre(
                "Ayman Belhcen",
                "Ingénierie Logicielle",
                "Java, SQL et Docker",
                "Développeur Backend Java",
                "Entreprise Test"
        );

        assertEquals(
                "Lettre generee par Gemini",
                lettre
        );
    }
}
