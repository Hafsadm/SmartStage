package ma.ensiasd.smartstage.dto;

/** Compétence demandée par l'offre mais absente du profil de l'étudiant. */
public class CompetenceManquanteDto {

    private String nom;
    private String categorie;
    private int poids;
    private boolean requise;

    public CompetenceManquanteDto() {
    }

    public CompetenceManquanteDto(String nom, String categorie, int poids, boolean requise) {
        this.nom = nom;
        this.categorie = categorie;
        this.poids = poids;
        this.requise = requise;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public int getPoids() {
        return poids;
    }

    public void setPoids(int poids) {
        this.poids = poids;
    }

    public boolean isRequise() {
        return requise;
    }

    public void setRequise(boolean requise) {
        this.requise = requise;
    }
}
