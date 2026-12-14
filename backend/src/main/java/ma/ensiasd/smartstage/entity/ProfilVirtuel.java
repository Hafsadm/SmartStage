package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** CV parsé d'un étudiant. Côté propriétaire de la relation OneToOne (clé étrangère etudiant_id). */
@Entity
@Table(name = "profil_virtuel")
public class ProfilVirtuel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "etudiant_id", nullable = false, unique = true)
    private Etudiant etudiant;

    @Column(name = "texte_brut_cv", columnDefinition = "text")
    private String texteBrutCv;

    @Column(name = "email_extrait", length = 180)
    private String emailExtrait;

    @Column(name = "niveau_etudes", length = 80)
    private String niveauEtudes;

    @Column(name = "filiere", length = 150)
    private String filiere;

    @Column(name = "competences", columnDefinition = "text")
    private String competences;

    @Column(name = "date_mise_a_jour", nullable = false)
    private LocalDateTime dateMiseAJour;

    @PrePersist
    @PreUpdate
    void avantSauvegarde() {
        if (emailExtrait != null) {
            emailExtrait = emailExtrait.trim().toLowerCase();
        }
        dateMiseAJour = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public String getTexteBrutCv() {
        return texteBrutCv;
    }

    public void setTexteBrutCv(String texteBrutCv) {
        this.texteBrutCv = texteBrutCv;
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

    public LocalDateTime getDateMiseAJour() {
        return dateMiseAJour;
    }

    public void setDateMiseAJour(LocalDateTime dateMiseAJour) {
        this.dateMiseAJour = dateMiseAJour;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProfilVirtuel other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
