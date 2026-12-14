package ma.ensiasd.smartstage.dto;

/** Réponse de POST /api/auth/login : JWT et profil étudiant. */
public class ConnexionResponse {

    private String token;
    private String type = "Bearer";
    private EtudiantResponse etudiant;

    public ConnexionResponse() {
    }

    public ConnexionResponse(String token, EtudiantResponse etudiant) {
        this.token = token;
        this.etudiant = etudiant;
    }

    public String getToken() {
        return token;
    }

    public String getType() {
        return type;
    }

    public EtudiantResponse getEtudiant() {
        return etudiant;
    }
}
