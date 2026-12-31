package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Trace d'un cycle de scraping. */
@Entity
@Table(name = "scraping_log")
public class ScrapingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "date_execution", nullable = false)
    private LocalDateTime dateExecution;
    @Column(length = 10, nullable = false)
    private String declencheur;
    private long dureeMs;
    private int collectees;
    private int ajoutees;
    private int doublons;
    private boolean fallbackUtilise;
    @Column(length = 10, nullable = false)
    private String statut;
    @Column(columnDefinition = "text")
    private String message;

    public ScrapingLog() {
    }

    public ScrapingLog(LocalDateTime dateExecution, String declencheur, long dureeMs, int collectees,
                       int ajoutees, int doublons, boolean fallbackUtilise, String statut, String message) {
        this.dateExecution = dateExecution;
        this.declencheur = declencheur;
        this.dureeMs = dureeMs;
        this.collectees = collectees;
        this.ajoutees = ajoutees;
        this.doublons = doublons;
        this.fallbackUtilise = fallbackUtilise;
        this.statut = statut;
        this.message = message;
    }

    public Long getId() { return id; }
    public LocalDateTime getDateExecution() { return dateExecution; }
    public String getDeclencheur() { return declencheur; }
    public long getDureeMs() { return dureeMs; }
    public int getCollectees() { return collectees; }
    public int getAjoutees() { return ajoutees; }
    public int getDoublons() { return doublons; }
    public boolean isFallbackUtilise() { return fallbackUtilise; }
    public String getStatut() { return statut; }
    public String getMessage() { return message; }
}
