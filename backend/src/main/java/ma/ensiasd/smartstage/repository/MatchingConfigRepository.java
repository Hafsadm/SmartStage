package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.MatchingConfig;

import java.util.Optional;

@ApplicationScoped
public class MatchingConfigRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    // Cache : la configuration est lue pour chaque offre évaluée (instance unique).
    private volatile Optional<MatchingConfig> cache;

    @Transactional
    public Optional<MatchingConfig> lire() {
        Optional<MatchingConfig> valeur = cache;
        if (valeur == null) {
            valeur = Optional.ofNullable(em.find(MatchingConfig.class, 1L));
            cache = valeur;
        }
        return valeur;
    }

    @Transactional
    public void save(MatchingConfig config) {
        em.merge(config);
        em.flush();
        cache = null;
    }
}
