package ma.ensiasd.smartstage.dto;

/** Détail d'un critère entrant dans le calcul du score de compatibilité. */
public class CritereScoreDto {

    private String code;
    private String libelle;
    private boolean actif;
    private double poidsBase;
    private double poidsEffectif;
    private Double score;
    private String explication;

    public CritereScoreDto() {
    }

    public CritereScoreDto(
            String code,
            String libelle,
            boolean actif,
            double poidsBase,
            double poidsEffectif,
            Double score,
            String explication) {
        this.code = code;
        this.libelle = libelle;
        this.actif = actif;
        this.poidsBase = poidsBase;
        this.poidsEffectif = poidsEffectif;
        this.score = score;
        this.explication = explication;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public double getPoidsBase() {
        return poidsBase;
    }

    public void setPoidsBase(double poidsBase) {
        this.poidsBase = poidsBase;
    }

    public double getPoidsEffectif() {
        return poidsEffectif;
    }

    public void setPoidsEffectif(double poidsEffectif) {
        this.poidsEffectif = poidsEffectif;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getExplication() {
        return explication;
    }

    public void setExplication(String explication) {
        this.explication = explication;
    }
}
