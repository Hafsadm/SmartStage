package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.ensiasd.smartstage.dto.ConnexionRequest;
import ma.ensiasd.smartstage.dto.ConnexionResponse;
import ma.ensiasd.smartstage.dto.EtudiantResponse;
import ma.ensiasd.smartstage.dto.InscriptionRequest;
import ma.ensiasd.smartstage.service.AuthService;

/** Inscription et connexion des comptes étudiant. */
@Path("/auth")
@RequestScoped
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    private AuthService authService;

    @POST
    @Path("/register")
    public Response register(InscriptionRequest request) {
        EtudiantResponse created = authService.register(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @POST
    @Path("/login")
    public Response login(ConnexionRequest request) {
        ConnexionResponse session = authService.login(request);
        return Response.ok(session).build();
    }
}
