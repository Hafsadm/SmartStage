package ma.ensiasd.smartstage.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Représentation JSON du profil virtuel étudiant (consultation et mise à jour). */
public class ProfilDto {

    private boolean profilPresent;
    private Long etudiantId;
    private String nom;
    private String prenom;
    private String emailCompte;
    private String emailExtrait;
    private String niveauEtudes;
    private String filiere;
    private String competences;
    private List<String> competencesListe = new ArrayList<>();
    private String texteBrutCv;
    private LocalDateTime dateMiseAJour;

    public boolean isProfilPresent() {
        return profilPresent;
    }

    public void setProfilPresent(boolean profilPresent) {
        this.profilPresent = profilPresent;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public void setEtudiantId(Long etudiantId) {
        this.etudiantId = etudiantId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmailCompte() {
        return emailCompte;
    }

    public void setEmailCompte(String emailCompte) {
        this.emailCompte = emailCompte;
    }

    public String getEmailExtrait() {
        return emailExtrait;
    }

    public void setEmailExtrait(String emailExtrait) {
        this.emailExtrait = emailExtrait;
    }

    public String getNiveauEtudes() {
        return niveauEtudes;
    }

    public void setNiveauEtudes(String niveauEtudes) {
        this.niveauEtudes = niveauEtudes;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public String getCompetences() {
        return competences;
    }

    public void setCompetences(String competences) {
        this.competences = competences;
    }

    public List<String> getCompetencesListe() {
        return competencesListe;
    }

    public void setCompetencesListe(List<String> competencesListe) {
        this.competencesListe = competencesListe;
    }

    public String getTexteBrutCv() {
        return texteBrutCv;
    }

    public void setTexteBrutCv(String texteBrutCv) {
        this.texteBrutCv = texteBrutCv;
    }

    public LocalDateTime getDateMiseAJour() {
        return dateMiseAJour;
    }

    public void setDateMiseAJour(LocalDateTime dateMiseAJour) {
        this.dateMiseAJour = dateMiseAJour;
    }
}
