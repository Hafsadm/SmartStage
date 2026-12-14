
package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import ma.ensiasd.smartstage.config.JwtRequired;
import ma.ensiasd.smartstage.service.LettreService;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@RequestScoped
@JwtRequired
@Path("/lettre")
@Produces(MediaType.APPLICATION_JSON)
public class LettreResource {

    @Inject
    private LettreService lettreService;

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager entityManager;

    @Context
    private SecurityContext securityContext;

    @POST
    @Path("/{offreId}")
    public Response genererLettre(
            @PathParam("offreId") Long offreId) {

        // 1. Recuperation de l'etudiant connecte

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

        // 2. Verification de l'identifiant de l'offre

        if (offreId == null || offreId <= 0) {

            return Response.status(400)
                    .entity(Map.of(
                            "erreur",
                            "Identifiant offre invalide"
                    ))
                    .build();
        }

        // 3. Recuperation des informations reelles

        List<Object[]> resultats =
                entityManager.createQuery(
                    """
                    SELECT e.prenom,
                           e.nom,
                           p.filiere,
                           p.competences,
                           o.titre,
                           o.entreprise,
                           o.emailContact
                    FROM Compatibilite c
                    JOIN c.etudiant e
                    LEFT JOIN e.profilVirtuel p
                    JOIN c.offreStage o
                    WHERE e.id = :etudiantId
                    AND o.id = :offreId
                    """,
                    Object[].class
                )
                .setParameter("etudiantId", etudiantId)
                .setParameter("offreId", offreId)
                .getResultList();

        // 4. Verification de la compatibilite

        if (resultats.isEmpty()) {

            return Response.status(404)
                    .entity(Map.of(
                            "erreur",
                            "Compatibilite introuvable"
                    ))
                    .build();
        }

        Object[] donnees = resultats.get(0);

        String prenom = (String) donnees[0];
        String nom = (String) donnees[1];
        String filiere = (String) donnees[2];
        String competences = (String) donnees[3];
        String titre = (String) donnees[4];
        String entreprise = (String) donnees[5];
        String emailContact = (String) donnees[6];

        // 5. Verification du profil

        if (filiere == null || filiere.isBlank()
                || competences == null
                || competences.isBlank()) {

            return Response.status(409)
                    .entity(Map.of(
                            "erreur",
                            "Veuillez completer votre profil"
                    ))
                    .build();
        }

        // 6. Generation de la lettre

        String nomComplet = prenom + " " + nom;

        String lettre = lettreService.genererLettre(
                nomComplet,
                filiere,
                competences,
                titre,
                entreprise
        );

        // 7. Construction de la reponse JSON

        Map<String, Object> reponse =
                new LinkedHashMap<>();

        reponse.put("offreId", offreId);
        reponse.put("intitule", titre);
        reponse.put("entreprise", entreprise);
        reponse.put("emailContact", emailContact);
        reponse.put("lettre", lettre);

        return Response.ok(reponse).build();
    }
}
