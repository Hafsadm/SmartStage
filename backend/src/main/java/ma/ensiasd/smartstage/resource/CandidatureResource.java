
package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import ma.ensiasd.smartstage.service.CandidatureService;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.NoSuchElementException;

@RequestScoped
@Path("/postuler")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CandidatureResource {

    @Inject
    private CandidatureService candidatureService;

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager entityManager;

    @Context
    private SecurityContext securityContext;

    @POST
    public Response postuler(PostulationRequest demande) {

        // 1. Verification de l'authentification

        Principal principal =
                securityContext.getUserPrincipal();

        if (principal == null) {

            return Response.status(401)
                    .header("WWW-Authenticate", "Bearer")
                    .entity(Map.of(
                            "erreur",
                            "Authentification obligatoire"
                    ))
                    .build();
        }

        // 2. Recuperation de l'etudiant connecte

        String email = principal.getName()
                .trim()
                .toLowerCase(Locale.ROOT);

        List<Long> etudiants = entityManager.createQuery(
                """
                SELECT e.id FROM Etudiant e
                WHERE e.email = :email
                """,
                Long.class
        )
        .setParameter("email", email)
        .getResultList();

        if (etudiants.isEmpty()) {

            return Response.status(403)
                    .entity(Map.of(
                            "erreur",
                            "Compte etudiant introuvable"
                    ))
                    .build();
        }

        Long etudiantId = etudiants.get(0);

        // 3. Verification de la requete

        if (demande == null) {

            return Response.status(400)
                    .entity(Map.of(
                            "erreur",
                            "Requete vide"
                    ))
                    .build();
        }

        try {

            // 4. Enregistrement de la candidature

            CandidatureService.CandidatureResult resultat =
                    candidatureService.postuler(
                            etudiantId,
                            demande.offreId,
                            demande.lettre
                    );

            Map<String, Object> reponse =
                    new LinkedHashMap<>();

            reponse.put("id", resultat.id());
            reponse.put("statut", resultat.statut());

            reponse.put(
                    "datePostulation",
                    resultat.datePostulation().toString()
            );

            return Response.ok(reponse).build();

        } catch (IllegalArgumentException e) {

            return Response.status(400)
                    .entity(Map.of(
                            "erreur", e.getMessage()
                    ))
                    .build();

        } catch (NoSuchElementException e) {

            return Response.status(404)
                    .entity(Map.of(
                            "erreur", e.getMessage()
                    ))
                    .build();
        }
    }

    public static class PostulationRequest {

        public Long offreId;

        public String lettre;
    }
}
