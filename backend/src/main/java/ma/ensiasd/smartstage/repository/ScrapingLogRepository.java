package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.ScrapingLog;

import java.util.List;

@ApplicationScoped
public class ScrapingLogRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    /** REQUIRES_NEW : la trace d'un échec survit au rollback du cycle. */
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void save(ScrapingLog log) {
        em.persist(log);
    }

    @Transactional
    public List<ScrapingLog> derniers(int max) {
        return em.createQuery("SELECT l FROM ScrapingLog l ORDER BY l.id DESC", ScrapingLog.class)
                .setMaxResults(max)
                .getResultList();
    }
}
