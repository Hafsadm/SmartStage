
package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonArray;
import jakarta.json.JsonReader;

import java.io.StringReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@ApplicationScoped
public class LettreService {

    // 1. Generation de la lettre modele

    public String genererLettreModele(
            String nomComplet,
            String filiere,
            String competences,
            String intitule,
            String entreprise) {

        return """
                Objet : Candidature pour un stage - %s

                Madame, Monsieur,

                Étudiant en %s, je souhaite vous présenter
                ma candidature pour le stage de %s
                au sein de votre entreprise %s.

                Mes compétences en %s constituent une base
                que je souhaite mettre en pratique et développer
                au sein de votre équipe.

                Je reste à votre disposition pour un entretien.

                Cordialement,
                %s
                """.formatted(
                    intitule,
                    filiere,
                    intitule,
                    entreprise,
                    competences,
                    nomComplet
                );
    }

    // 2. Generation de la lettre avec Gemini

    public String genererLettreGemini(
            String nomComplet,
            String filiere,
            String competences,
            String intitule,
            String entreprise)
            throws IOException, InterruptedException {

        String apiKey = System.getenv("GEMINI_API_KEY");
        String model = System.getenv("GEMINI_MODEL");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Cle Gemini absente");
        }

        if (model == null || model.isBlank()) {
            model = "gemini-3.5-flash-lite";
        }

        // Nouveau prompt optimise

        String prompt = """
                Tu es un assistant spécialisé dans la rédaction
                de lettres de motivation pour les étudiants.

                Rédige une lettre de motivation professionnelle
                en français à partir des informations suivantes :

                Nom complet : %s
                Filière : %s
                Compétences : %s
                Intitulé du stage : %s
                Entreprise : %s

                Respecte les règles suivantes :
                - Personnalise la lettre selon le profil et le stage.
                - Utilise uniquement les informations fournies.
                - N'invente aucune expérience ni compétence.
                - N'invente aucune information sur l'entreprise.
                - Ne laisse aucun champ entre crochets.
                - N'ajoute pas d'adresse, de téléphone ou de date.
                - Commence par l'objet de la candidature.
                - Rédige entre 150 et 200 mots.
                - Termine par le nom complet fourni.
                - Utilise du texte simple, sans Markdown.
                - Retourne uniquement la lettre de motivation.
                """.formatted(
                    nomComplet,
                    filiere,
                    competences,
                    intitule,
                    entreprise
                );

        JsonObject body = Json.createObjectBuilder()
                .add("contents", Json.createArrayBuilder()
                    .add(Json.createObjectBuilder()
                        .add("parts", Json.createArrayBuilder()
                            .add(Json.createObjectBuilder()
                                .add("text", prompt)))))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                    "https://generativelanguage.googleapis.com"
                    + "/v1beta/models/" + model
                    + ":generateContent"))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(
                    body.toString()))
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(
                "Erreur Gemini HTTP " + response.statusCode());
        }

        try (JsonReader reader = Json.createReader(
                new StringReader(response.body()))) {

            JsonObject result = reader.readObject();
            JsonArray candidates = result.getJsonArray("candidates");

            if (candidates == null || candidates.isEmpty()) {
                throw new IOException("Reponse Gemini vide");
            }

            JsonObject candidate = candidates.getJsonObject(0);

            if (!"STOP".equals(
                    candidate.getString("finishReason", ""))) {
                throw new IOException("Generation Gemini incomplete");
            }

            JsonObject content = candidate.getJsonObject("content");

            if (content == null) {
                throw new IOException("Contenu Gemini absent");
            }

            JsonArray parts = content.getJsonArray("parts");

            if (parts == null || parts.isEmpty()) {
                throw new IOException("Texte Gemini absent");
            }

            StringBuilder lettre = new StringBuilder();

            for (int i = 0; i < parts.size(); i++) {

                JsonObject part = parts.getJsonObject(i);

                if (!part.getBoolean("thought", false)) {
                    lettre.append(part.getString("text", ""));
                }
            }

            if (lettre.toString().isBlank()) {
                throw new IOException("Lettre Gemini vide");
            }

            return lettre.toString().strip();
        }
    }

    // 3. Generation avec fallback automatique

    public String genererLettre(
            String nomComplet,
            String filiere,
            String competences,
            String intitule,
            String entreprise) {

        try {

            return genererLettreGemini(
                    nomComplet,
                    filiere,
                    competences,
                    intitule,
                    entreprise
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

        } catch (IOException e) {

            String message = String.valueOf(e.getMessage());
            String apiKey = System.getenv("GEMINI_API_KEY");

            if (apiKey != null && !apiKey.isBlank()) {
                message = message.replace(apiKey, "[MASQUE]");
            }

            System.err.println(
                    "Gemini indisponible : "
                    + e.getClass().getSimpleName()
                    + " - " + message
            );

        } catch (RuntimeException e) {

            System.err.println(
                    "Erreur Gemini : "
                    + e.getClass().getSimpleName()
            );
        }

        return genererLettreModele(
                nomComplet,
                filiere,
                competences,
                intitule,
                entreprise
        );
    }
}
