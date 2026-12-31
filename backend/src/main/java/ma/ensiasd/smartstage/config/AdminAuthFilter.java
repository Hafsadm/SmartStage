package ma.ensiasd.smartstage.config;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 401 sans JWT valide, 403 si le rôle n'est pas ADMIN. */
@Provider
@AdminRequired
@Priority(Priorities.AUTHENTICATION)
public class AdminAuthFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext ctx) {
        String header = ctx.getHeaderString("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            refuser(ctx, 401, "Authentification obligatoire");
            return;
        }
        try {
            // JWT_SECRET est validé au démarrage par AuthService.
            String role = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(System.getenv("JWT_SECRET").getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(header.substring(7).trim())
                    .getPayload()
                    .get("role", String.class);
            if (!"ADMIN".equals(role)) {
                refuser(ctx, 403, "Accès réservé aux administrateurs");
            }
        } catch (JwtException | IllegalArgumentException e) {
            refuser(ctx, 401, "Token invalide ou expire");
        }
    }

    private static void refuser(ContainerRequestContext ctx, int statut, String message) {
        ctx.abortWith(Response.status(statut)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("erreur", message))
                .build());
    }
}
