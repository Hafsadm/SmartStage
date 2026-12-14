package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Score de rapprochement entre un étudiant et une offre.
 * Une seule ligne par couple (etudiant, offre).
 */
@Entity
@Table(
        name = "compatibilite",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_compatibilite_etudiant_offre",
                columnNames = {"etudiant_id", "offre_stage_id"}
        )
)
public class Compatibilite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "offre_stage_id", nullable = false)
    private OffreStage offreStage;

    @Column(name = "score_global")
    private Double scoreGlobal;

    @Column(name = "score_competences")
    private Double scoreCompetences;

    @Column(name = "score_filiere")
    private Double scoreFiliere;

    @Column(name = "score_texte")
    private Double scoreTexte;

    @Column(name = "competences_manquantes", columnDefinition = "text")
    private String competencesManquantes;

    @Column(name = "lettre_motivation", columnDefinition = "text")
    private String lettreMotivation;

    @Column(name = "statut", length = 40)
    private String statut;

    @Column(name = "date_postulation")
    private LocalDateTime datePostulation;

    public Long getId() {
        return id;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public OffreStage getOffreStage() {
        return offreStage;
    }

    public void setOffreStage(OffreStage offreStage) {
        this.offreStage = offreStage;
    }

    public Double getScoreGlobal() {
        return scoreGlobal;
    }

    public void setScoreGlobal(Double scoreGlobal) {
        this.scoreGlobal = scoreGlobal;
    }

    public Double getScoreCompetences() {
        return scoreCompetences;
    }

    public void setScoreCompetences(Double scoreCompetences) {
        this.scoreCompetences = scoreCompetences;
    }

    public Double getScoreFiliere() {
        return scoreFiliere;
    }

    public void setScoreFiliere(Double scoreFiliere) {
        this.scoreFiliere = scoreFiliere;
    }

    public Double getScoreTexte() {
        return scoreTexte;
    }

    public void setScoreTexte(Double scoreTexte) {
        this.scoreTexte = scoreTexte;
    }

    public String getCompetencesManquantes() {
        return competencesManquantes;
    }

    public void setCompetencesManquantes(String competencesManquantes) {
        this.competencesManquantes = competencesManquantes;
    }

    public String getLettreMotivation() {
        return lettreMotivation;
    }

    public void setLettreMotivation(String lettreMotivation) {
        this.lettreMotivation = lettreMotivation;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getDatePostulation() {
        return datePostulation;
    }

    public void setDatePostulation(LocalDateTime datePostulation) {
        this.datePostulation = datePostulation;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Compatibilite other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
