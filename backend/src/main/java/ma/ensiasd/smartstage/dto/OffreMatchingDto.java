package ma.ensiasd.smartstage.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Offre de stage enrichie avec son score de compatibilité détaillé pour l'étudiant connecté. */
public class OffreMatchingDto {

    private Long id;
    private String titre;
    private String entreprise;
    private String ville;
    private String description;
    private String urlUnique;
    private String emailContact;
    private String source;
    private LocalDateTime datePublication;

    private Double scoreGlobal;
    private Double scoreAvantPlafond;
    private Double scoreCompetences;
    private Double scoreCompetencesRequises;
    private Double scoreCompetencesOptionnelles;
    private Double scoreFiliere;
    private Double scoreTexte;

    private boolean plafonne;
    private String avertissement;

    private List<String> competencesPresentes = new ArrayList<>();
    private List<CompetenceManquanteDto> competencesManquantes = new ArrayList<>();
    private List<CritereScoreDto> detailsCriteres = new ArrayList<>();

    private String statut;
    private LocalDateTime datePostulation;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getEntreprise() {
        return entreprise;
    }

    public void setEntreprise(String entreprise) {
        this.entreprise = entreprise;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUrlUnique() {
        return urlUnique;
    }

    public void setUrlUnique(String urlUnique) {
        this.urlUnique = urlUnique;
    }

    public String getEmailContact() {
        return emailContact;
    }

    public void setEmailContact(String emailContact) {
        this.emailContact = emailContact;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getDatePublication() {
        return datePublication;
    }

    public void setDatePublication(LocalDateTime datePublication) {
        this.datePublication = datePublication;
    }

    public Double getScoreGlobal() {
        return scoreGlobal;
    }

    public void setScoreGlobal(Double scoreGlobal) {
        this.scoreGlobal = scoreGlobal;
    }

    public Double getScoreAvantPlafond() {
        return scoreAvantPlafond;
    }

    public void setScoreAvantPlafond(Double scoreAvantPlafond) {
        this.scoreAvantPlafond = scoreAvantPlafond;
    }

    public Double getScoreCompetences() {
        return scoreCompetences;
    }

    public void setScoreCompetences(Double scoreCompetences) {
        this.scoreCompetences = scoreCompetences;
    }

    public Double getScoreCompetencesRequises() {
        return scoreCompetencesRequises;
    }

    public void setScoreCompetencesRequises(Double scoreCompetencesRequises) {
        this.scoreCompetencesRequises = scoreCompetencesRequises;
    }

    public Double getScoreCompetencesOptionnelles() {
        return scoreCompetencesOptionnelles;
    }

    public void setScoreCompetencesOptionnelles(Double scoreCompetencesOptionnelles) {
        this.scoreCompetencesOptionnelles = scoreCompetencesOptionnelles;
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

    public boolean isPlafonne() {
        return plafonne;
    }

    public void setPlafonne(boolean plafonne) {
        this.plafonne = plafonne;
    }

    public String getAvertissement() {
        return avertissement;
    }

    public void setAvertissement(String avertissement) {
        this.avertissement = avertissement;
    }

    public List<String> getCompetencesPresentes() {
        return competencesPresentes;
    }

    public void setCompetencesPresentes(List<String> competencesPresentes) {
        this.competencesPresentes = competencesPresentes;
    }

    public List<CompetenceManquanteDto> getCompetencesManquantes() {
        return competencesManquantes;
    }

    public void setCompetencesManquantes(List<CompetenceManquanteDto> competencesManquantes) {
        this.competencesManquantes = competencesManquantes;
    }

    public List<CritereScoreDto> getDetailsCriteres() {
        return detailsCriteres;
    }

    public void setDetailsCriteres(List<CritereScoreDto> detailsCriteres) {
        this.detailsCriteres = detailsCriteres;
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
}
