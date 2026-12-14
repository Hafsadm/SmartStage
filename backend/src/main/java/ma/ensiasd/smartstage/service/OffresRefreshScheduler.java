package ma.ensiasd.smartstage.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import ma.ensiasd.smartstage.dto.RefreshResult;
import ma.ensiasd.smartstage.repository.OffreStageRepository;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Timer planifié pour la collecte périodique des offres de stage
 * et initialisation du jeu de secours si la base est vide au démarrage.
 */
@Singleton
@Startup
public class OffresRefreshScheduler {

    private static final Logger LOGGER = Logger.getLogger(OffresRefreshScheduler.class.getName());

    @Inject
    private OffreStageRepository offreStageRepository;

    @Inject
    private ScraperService scraperService;

    @PostConstruct
    void initialiserAuDemarrage() {
        try {
            if (offreStageRepository.countAll() == 0L) {
                RefreshResult result = scraperService.chargerOffresSecours();
                LOGGER.log(Level.INFO, "Initialisation des offres au démarrage : {0}", result.getMessage());
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Impossible d'initialiser les offres au démarrage", e);
        }
    }

    /** Exécution automatique toutes les 6 heures (timer non persistant compatible Docker). */
    @Schedule(hour = "*/6", minute = "0", second = "0", persistent = false)
    public void rafraichissementPlanifie() {
        try {
            RefreshResult result = scraperService.rafraichirOffres();
            LOGGER.log(Level.INFO, "Rafraîchissement planifié terminé ({0}) : +{1} offres",
                    new Object[]{result.getMode(), result.getAjoutees()});
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Échec du rafraîchissement planifié des offres", e);
        }
    }
}
