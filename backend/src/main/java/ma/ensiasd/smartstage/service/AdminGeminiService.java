package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Logger;

/** Appel texte à Gemini (même configuration que LettreService). */
@ApplicationScoped
public class AdminGeminiService {

    private static final Logger LOGGER = Logger.getLogger(AdminGeminiService.class.getName());

    public Optional<String> generer(String prompt) {
        String cle = System.getenv("GEMINI_API_KEY");
        if (cle == null || cle.isBlank()) {
            return Optional.empty();
        }
        String model = System.getenv("GEMINI_MODEL");
        if (model == null || model.isBlank()) {
            model = "gemini-3.5-flash-lite";
        }
        try {
            String corps = Json.createObjectBuilder()
                    .add("contents", Json.createArrayBuilder().add(Json.createObjectBuilder()
                            .add("parts", Json.createArrayBuilder()
                                    .add(Json.createObjectBuilder().add("text", prompt)))))
                    .build().toString();
            HttpRequest requete = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                            + model + ":generateContent"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", cle)
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(corps))
                    .build();
            HttpResponse<String> reponse = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10)).build()
                    .send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() != 200) {
                LOGGER.warning("Gemini HTTP " + reponse.statusCode());
                return Optional.empty();
            }
            try (JsonReader reader = Json.createReader(new StringReader(reponse.body()))) {
                JsonObject candidat = reader.readObject().getJsonArray("candidates").getJsonObject(0);
                StringBuilder texte = new StringBuilder();
                for (JsonObject part : candidat.getJsonObject("content").getJsonArray("parts")
                        .getValuesAs(JsonObject.class)) {
                    if (!part.getBoolean("thought", false)) {
                        texte.append(part.getString("text", ""));
                    }
                }
                return Optional.of(texte.toString().strip()).filter(t -> !t.isEmpty());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.warning("Gemini indisponible : " + e.getClass().getSimpleName());
        }
        return Optional.empty();
    }
}
