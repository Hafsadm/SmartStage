
package ma.ensiasd.smartstage.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import ma.ensiasd.smartstage.service.LettreService;

@Path("/lettre")
@Produces(MediaType.APPLICATION_JSON)
public class LettreResource {

    @Inject
    private LettreService lettreService;

    @POST
    @Path("/test")
    public JsonObject testerLettre() {

        String lettre = lettreService.genererLettre(
                "Etudiant Demo",
                "Ingenierie Logicielle",
                "Java, SQL, Git et Docker",
                "Developpeur Backend Java",
                "Entreprise Demo"
        );

        return Json.createObjectBuilder()
                .add("lettre", lettre)
                .build();
    }
}
