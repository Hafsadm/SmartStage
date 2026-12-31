package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Compte étudiant. Le profil CV et les compatibilités référencent cette entité. */
@Entity
@Table(name = "etudiant")
public class Etudiant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    @Column(name = "email", nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "mot_de_passe_hash", nullable = false, length = 255)
    private String motDePasseHash;

    /** STUDENT ou ADMIN (null sur les comptes antérieurs = STUDENT). */
    @Column(name = "role", length = 20)
    private String role = "STUDENT";

    @Column(name = "date_inscription", nullable = false)
    private LocalDateTime dateInscription;

    @OneToOne(mappedBy = "etudiant", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ProfilVirtuel profilVirtuel;

    @PrePersist
    @PreUpdate
    void avantSauvegarde() {
        if (email != null) {
            email = email.trim().toLowerCase();
        }
        if (dateInscription == null) {
            dateInscription = LocalDateTime.now();
        }
    }

    public String getRole() {
        return role == null ? "STUDENT" : role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getId() {
        return id;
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public LocalDateTime getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(LocalDateTime dateInscription) {
        this.dateInscription = dateInscription;
    }

    public ProfilVirtuel getProfilVirtuel() {
        return profilVirtuel;
    }

    public void setProfilVirtuel(ProfilVirtuel profilVirtuel) {
        this.profilVirtuel = profilVirtuel;
        if (profilVirtuel != null && profilVirtuel.getEtudiant() != this) {
            profilVirtuel.setEtudiant(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Etudiant other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
