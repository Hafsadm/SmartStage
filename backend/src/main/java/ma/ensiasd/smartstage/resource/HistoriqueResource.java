
package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import ma.ensiasd.smartstage.config.JwtRequired;
import ma.ensiasd.smartstage.service.CandidatureService;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RequestScoped
@JwtRequired
@Path("/historique")
@Produces(MediaType.APPLICATION_JSON)
public class HistoriqueResource {

    @Inject
    private CandidatureService candidatureService;

    @Context
    private SecurityContext securityContext;

    @GET
    public Response getHistorique() {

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

        // 2. Recuperation de l'identifiant etudiant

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

        // 3. Recuperation de l'historique

        List<CandidatureService.HistoriqueResult>
                historique =
                candidatureService.getHistorique(
                        etudiantId
                );

        // 4. Retourner la liste au frontend

        return Response.ok(historique).build();
    }
}
