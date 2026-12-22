package ma.ensiasd.smartstage.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.ext.ReaderInterceptor;
import jakarta.ws.rs.ext.ReaderInterceptorContext;

import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Erreurs levées par JAX-RS avant d'entrer dans POST /api/profil/cv (multipart illisible,
 * mauvais Content-Type...) : réponse JSON { "erreur": "..." }. Les autres routes sont inchangées.
 */
@Provider
public class CvUploadExceptionMapper
        implements ExceptionMapper<WebApplicationException>, ReaderInterceptor {

    private static final Logger LOGGER = Logger.getLogger(CvUploadExceptionMapper.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException exception) {
        Response original = exception.getResponse();
        if (!estUploadCv() || original.getStatus() < 400) {
            return original;
        }
        LOGGER.log(Level.WARNING, "Requête POST /api/profil/cv rejetée", exception);
        String message = original.getStatus() == 415
                ? "Envoyez le CV en multipart/form-data (champ 'file')."
                : "Envoi du CV impossible : requête invalide ou fichier trop volumineux (5 Mo maximum).";
        return Response.fromResponse(original)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("erreur", message))
                .build();
    }

    /** Corps illisible ou au-delà de la limite WildFly (10 Mo) : sinon 500 sans JSON. */
    @Override
    public Object aroundReadFrom(ReaderInterceptorContext context) throws IOException {
        try {
            return context.proceed();
        } catch (IOException e) {
            if (!estUploadCv()) {
                throw e;
            }
            throw new WebApplicationException(e, Response.Status.REQUEST_ENTITY_TOO_LARGE);
        }
    }

    private boolean estUploadCv() {
        return "profil/cv".equals(uriInfo.getPath().replaceAll("^/+|/+$", ""));
    }
}
