package ma.ensiasd.smartstage.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Active JAX-RS : toutes les ressources REST sont exposées sous /api. */
@ApplicationPath("/api")
public class JaxRsApplication extends Application {
}
