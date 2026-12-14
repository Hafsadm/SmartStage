package ma.ensiasd.smartstage.exception;

/** Erreur métier d'authentification, traduite en statut HTTP par AuthExceptionMapper. */
public class AuthException extends RuntimeException {

    private final int status;

    public AuthException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static AuthException emailDejaUtilise() {
        return new AuthException(409, "Un compte existe déjà avec cet email.");
    }

    public static AuthException identifiantsInvalides() {
        return new AuthException(401, "Email ou mot de passe incorrect.");
    }

    public static AuthException requeteInvalide(String message) {
        return new AuthException(400, message);
    }
}
