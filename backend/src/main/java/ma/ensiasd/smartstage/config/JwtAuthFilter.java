
package ma.ensiasd.smartstage.config;

import io.jsonwebtoken.JwtException;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import ma.ensiasd.smartstage.service.AuthService;

import java.security.Principal;
import java.util.Map;

@Provider
@ApplicationScoped
@JwtRequired
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    @Inject
    private AuthService authService;

    @Override
    public void filter(ContainerRequestContext requestContext) {

        // 1. Recuperation du header Authorization

        String authorization = requestContext.getHeaderString(
                HttpHeaders.AUTHORIZATION
        );

        // 2. Verification du format Bearer

        if (authorization == null
                || !authorization.regionMatches(
                        true, 0, "Bearer ", 0, 7
                )) {

            refuserAcces(requestContext);
            return;
        }

        // 3. Extraction du token

        String token = authorization.substring(7).trim();

        try {

            // 4. Validation du JWT

            Long etudiantId =
                    authService.validerToken(token);

            // 5. Recuperation du contexte actuel

            SecurityContext ancienContexte =
                    requestContext.getSecurityContext();

            boolean connexionSecurisee =
                    ancienContexte.isSecure();

            // 6. Creation du nouveau contexte de securite

            requestContext.setSecurityContext(
                    new SecurityContext() {

                        @Override
                        public Principal getUserPrincipal() {

                            return () -> etudiantId.toString();
                        }

                        @Override
                        public boolean isUserInRole(String role) {

                            return "ETUDIANT".equals(role);
                        }

                        @Override
                        public boolean isSecure() {

                            return connexionSecurisee;
                        }

                        @Override
                        public String getAuthenticationScheme() {

                            return "Bearer";
                        }
                    }
            );

        } catch (JwtException | IllegalArgumentException e) {

            refuserAcces(requestContext);
        }
    }

    private void refuserAcces(
            ContainerRequestContext requestContext) {

        requestContext.abortWith(

                Response.status(Response.Status.UNAUTHORIZED)

                        .header(
                                HttpHeaders.WWW_AUTHENTICATE,
                                "Bearer"
                        )

                        .type(MediaType.APPLICATION_JSON)

                        .entity(Map.of(
                                "erreur",
                                "Token absent, invalide ou expire"
                        ))

                        .build()
        );
    }
}
