package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.ensiasd.smartstage.config.AdminRequired;
import ma.ensiasd.smartstage.repository.OffreStageRepository;
import ma.ensiasd.smartstage.repository.ScrapingLogRepository;
import ma.ensiasd.smartstage.service.AdminService;
import ma.ensiasd.smartstage.service.ScraperService;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

@RequestScoped
@AdminRequired
@Path("/admin")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AdminResource {

    @Inject private AdminService admin;
    @Inject private ScraperService scraper;
    @Inject private ScrapingLogRepository logs;
    @Inject private OffreStageRepository offres;

    public static class Poids {
        public int alpha;
        public int beta;
        public int gamma;
    }

    public static class Paire {
        public Long etudiantId;
        public Long offreId;
    }

    public static class NouvelleOffre {
        public String titre;
        public String entreprise;
        public String ville;
        public String description;
        public String urlUnique;
        public String emailContact;
    }

    @GET @Path("/stats")
    public Response stats() {
        return repondre(admin::stats);
    }

    @GET @Path("/scraping/status")
    public Response statutScraping() {
        return repondre(() -> Map.of("totalOffres", offres.countAll(), "logs", logs.derniers(30)));
    }

    @POST @Path("/scraping/run") @Consumes(MediaType.WILDCARD)
    public Response lancerScraping() {
        return repondre(scraper::rafraichirOffres);
    }

    @GET @Path("/matching/config")
    public Response config() {
        return repondre(admin::config);
    }

    @PUT @Path("/matching/config")
    public Response modifierConfig(Poids p) {
        return repondre(() -> admin.enregistrerConfig(exiger(p).alpha, p.beta, p.gamma));
    }

    @POST @Path("/matching/recalculate") @Consumes(MediaType.WILDCARD)
    public Response recalculer() {
        return repondre(admin::recalculer);
    }

    @GET @Path("/matching/audit")
    public Response audit(@QueryParam("etudiantId") Long etudiantId, @QueryParam("offreId") Long offreId) {
        return repondre(() -> admin.audit(etudiantId, offreId));
    }

    @POST @Path("/matching/explain")
    public Response expliquer(Paire p) {
        return repondre(() -> admin.expliquer(exiger(p).etudiantId, p.offreId));
    }

    @GET @Path("/offres")
    public Response offres() {
        return repondre(offres::findAllOrderByDateDesc);
    }

    @POST @Path("/offres")
    public Response ajouter(NouvelleOffre o) {
        return repondre(() -> admin.ajouterOffre(exiger(o).titre, o.entreprise, o.ville, o.description,
                o.urlUnique, o.emailContact));
    }

    @DELETE @Path("/offres/{id}")
    public Response supprimer(@PathParam("id") Long id, @QueryParam("force") boolean force) {
        return repondre(() -> {
            admin.supprimerOffre(id, force);
            return Map.of("supprimee", id);
        });
    }

    @GET @Path("/etudiants")
    public Response etudiants() {
        return repondre(admin::vueEtudiants);
    }

    private static <T> T exiger(T corps) {
        if (corps == null) {
            throw new IllegalArgumentException("Corps de requête manquant");
        }
        return corps;
    }

    private static Response repondre(Supplier<?> action) {
        try {
            return Response.ok(action.get()).build();
        } catch (IllegalArgumentException e) {
            return erreur(400, e);
        } catch (NoSuchElementException e) {
            return erreur(404, e);
        } catch (IllegalStateException e) {
            return erreur(409, e);
        }
    }

    private static Response erreur(int statut, RuntimeException e) {
        return Response.status(statut).entity(Map.of("erreur", e.getMessage())).build();
    }
}
