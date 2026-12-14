package ma.ensiasd.smartstage.dto;

import java.util.ArrayList;
import java.util.List;

/** Réponse globale de GET /api/offres pour le tableau de bord classé. */
public class OffresDashboardResponse {

    private boolean profilPresent;
    private String filiereEtudiant;
    private String niveauEtudes;
    private List<String> competencesEtudiant = new ArrayList<>();
    private int total;
    private List<OffreMatchingDto> offres = new ArrayList<>();

    public boolean isProfilPresent() {
        return profilPresent;
    }

    public void setProfilPresent(boolean profilPresent) {
        this.profilPresent = profilPresent;
    }

    public String getFiliereEtudiant() {
        return filiereEtudiant;
    }

    public void setFiliereEtudiant(String filiereEtudiant) {
        this.filiereEtudiant = filiereEtudiant;
    }

    public String getNiveauEtudes() {
        return niveauEtudes;
    }

    public void setNiveauEtudes(String niveauEtudes) {
        this.niveauEtudes = niveauEtudes;
    }

    public List<String> getCompetencesEtudiant() {
        return competencesEtudiant;
    }

    public void setCompetencesEtudiant(List<String> competencesEtudiant) {
        this.competencesEtudiant = competencesEtudiant;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<OffreMatchingDto> getOffres() {
        return offres;
    }

    public void setOffres(List<OffreMatchingDto> offres) {
        this.offres = offres;
    }
}
