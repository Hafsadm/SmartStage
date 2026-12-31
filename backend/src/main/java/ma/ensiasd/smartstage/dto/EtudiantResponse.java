package ma.ensiasd.smartstage.dto;

import ma.ensiasd.smartstage.entity.Etudiant;

import java.time.LocalDateTime;

/** Compte étudiant exposé par l'API, sans le hash du mot de passe. */
public class EtudiantResponse {

    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private LocalDateTime dateInscription;
    private String role;

    public static EtudiantResponse from(Etudiant etudiant) {
        EtudiantResponse response = new EtudiantResponse();
        response.id = etudiant.getId();
        response.nom = etudiant.getNom();
        response.prenom = etudiant.getPrenom();
        response.email = etudiant.getEmail();
        response.dateInscription = etudiant.getDateInscription();
        response.role = etudiant.getRole();
        return response;
    }

    public String getRole() {
        return role;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public LocalDateTime getDateInscription() {
        return dateInscription;
    }
}
