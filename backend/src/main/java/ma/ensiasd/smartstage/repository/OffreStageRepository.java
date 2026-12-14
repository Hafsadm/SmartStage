package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.OffreStage;

import java.util.List;
import java.util.Optional;

/** Accès JPA aux offres de stage collectées. */
@ApplicationScoped
public class OffreStageRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @Transactional
    public Optional<OffreStage> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(OffreStage.class, id));
    }

    @Transactional
    public Optional<OffreStage> findByUrlUnique(String urlUnique) {
        if (urlUnique == null || urlUnique.isBlank()) {
            return Optional.empty();
        }
        List<OffreStage> found = em.createQuery(
                        "SELECT o FROM OffreStage o WHERE o.urlUnique = :url", OffreStage.class)
                .setParameter("url", urlUnique.trim())
                .setMaxResults(1)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Transactional
    public boolean existsByUrlUnique(String urlUnique) {
        if (urlUnique == null || urlUnique.isBlank()) {
            return false;
        }
        Long count = em.createQuery(
                        "SELECT COUNT(o) FROM OffreStage o WHERE o.urlUnique = :url", Long.class)
                .setParameter("url", urlUnique.trim())
                .getSingleResult();
        return count != null && count > 0;
    }

    @Transactional
    public List<OffreStage> findAllOrderByDateDesc() {
        return em.createQuery(
                        "SELECT o FROM OffreStage o ORDER BY o.datePublication DESC, o.id DESC",
                        OffreStage.class)
                .getResultList();
    }

    @Transactional
    public long countAll() {
        Long count = em.createQuery("SELECT COUNT(o) FROM OffreStage o", Long.class).getSingleResult();
        return count != null ? count : 0L;
    }

    @Transactional
    public OffreStage save(OffreStage offre) {
        if (offre.getId() == null) {
            em.persist(offre);
        } else {
            offre = em.merge(offre);
        }
        em.flush();
        return offre;
    }
}
