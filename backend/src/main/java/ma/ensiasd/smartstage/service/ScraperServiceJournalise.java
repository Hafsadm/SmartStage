package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Specializes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.dto.RefreshResult;
import ma.ensiasd.smartstage.entity.ScrapingLog;
import ma.ensiasd.smartstage.repository.ScrapingLogRepository;

import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Remplace ScraperService dans CDI (sans le modifier) : enregistre un ScrapingLog pour chaque cycle,
 * qu'il vienne du planificateur, du bouton étudiant ou du bouton admin.
 */
@Specializes
@ApplicationScoped
public class ScraperServiceJournalise extends ScraperService {

    private static final Logger LOGGER = Logger.getLogger(ScraperServiceJournalise.class.getName());
    private static final ThreadLocal<int[]> COLLECTEES = new ThreadLocal<>();

    @Inject
    private ScrapingLogRepository logs;

    @Override
    @Transactional
    public RefreshResult rafraichirOffres() {
        boolean auto = StackWalker.getInstance().walk(pile -> pile.anyMatch(
                f -> f.getClassName().startsWith(OffresRefreshScheduler.class.getName())));
        String declencheur = auto ? "AUTO" : "MANUEL";
        LocalDateTime debut = LocalDateTime.now();
        long t0 = System.nanoTime();
        int[] compteur = new int[1];
        COLLECTEES.set(compteur);
        try {
            RefreshResult r = super.rafraichirOffres();
            enregistrer(new ScrapingLog(debut, declencheur, duree(t0), compteur[0], r.getAjoutees(),
                    r.getIgnoreesDoublons(), !"SCRAPING".equals(r.getMode()), "SUCCES",
                    r.getMessage() + " " + String.join(" | ", r.getAvertissements())));
            return r;
        } catch (RuntimeException e) {
            enregistrer(new ScrapingLog(debut, declencheur, duree(t0), compteur[0], 0, 0, false,
                    "ECHEC", e.getClass().getSimpleName()));
            throw e;
        } finally {
            COLLECTEES.remove();
        }
    }

    @Override
    protected void noterCollecte(int nombre) {
        int[] compteur = COLLECTEES.get();
        if (compteur != null) {
            compteur[0] += nombre;
        }
    }

    private static long duree(long t0) {
        return (System.nanoTime() - t0) / 1_000_000;
    }

    private void enregistrer(ScrapingLog log) {
        try {
            logs.save(log);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Journal de scraping non enregistré", e);
        }
    }
}
