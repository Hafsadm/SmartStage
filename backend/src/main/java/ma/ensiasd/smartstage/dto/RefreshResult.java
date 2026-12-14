package ma.ensiasd.smartstage.dto;

import java.util.ArrayList;
import java.util.List;

/** Résumé retourné par POST /api/offres/refresh. */
public class RefreshResult {

    private int ajoutees;
    private int ignoreesDoublons;
    private long totalEnBase;
    private String mode;
    private List<String> avertissements = new ArrayList<>();
    private String message;

    public int getAjoutees() {
        return ajoutees;
    }

    public void setAjoutees(int ajoutees) {
        this.ajoutees = ajoutees;
    }

    public int getIgnoreesDoublons() {
        return ignoreesDoublons;
    }

    public void setIgnoreesDoublons(int ignoreesDoublons) {
        this.ignoreesDoublons = ignoreesDoublons;
    }

    public long getTotalEnBase() {
        return totalEnBase;
    }

    public void setTotalEnBase(long totalEnBase) {
        this.totalEnBase = totalEnBase;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public List<String> getAvertissements() {
        return avertissements;
    }

    public void setAvertissements(List<String> avertissements) {
        this.avertissements = avertissements;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
