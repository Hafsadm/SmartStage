package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

/** Endpoint de diagnostic : vérifie que l'API répond ET que la base PostgreSQL est joignable. */
@Path("/ping")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class PingResource {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @GET
    public Map<String, Object> ping() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("api", "OK");
        try {
            em.createNativeQuery("select 1").getSingleResult();
            out.put("database", "OK");
        } catch (Exception e) {
            out.put("database", "ERREUR : " + e.getMessage());
        }
        return out;
    }
}
