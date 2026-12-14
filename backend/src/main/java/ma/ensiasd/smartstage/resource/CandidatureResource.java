
package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import ma.ensiasd.smartstage.config.JwtRequired;
import ma.ensiasd.smartstage.service.CandidatureService;

import java.security.Principal;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.NoSuchElementException;

@RequestScoped
@JwtRequired
@Path("/postuler")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CandidatureResource {

    @Inject
    private CandidatureService candidatureService;

    @Context
    private SecurityContext securityContext;

    @POST
    public Response postuler(PostulationRequest demande) {

        // 1. Recuperation de l'identite authentifiee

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

        Long etudiantId;

        try {

            etudiantId = Long.parseLong(
                    principal.getName()
            );

            if (etudiantId <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {

            return Response.status(401)
                    .header("WWW-Authenticate", "Bearer")
                    .entity(Map.of(
                            "erreur",
                            "Identite etudiant invalide"
                    ))
                    .build();
        }

        // 2. Verification de la requete

        if (demande == null) {

            return Response.status(400)
                    .entity(Map.of(
                            "erreur",
                            "Requete vide"
                    ))
                    .build();
        }

        try {

            // 3. Enregistrement de la candidature

            CandidatureService.CandidatureResult resultat =
                    candidatureService.postuler(
                            etudiantId,
                            demande.offreId,
                            demande.lettre
                    );

            // 4. Construction de la reponse JSON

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
