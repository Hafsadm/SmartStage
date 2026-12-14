package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.Compatibilite;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Accès JPA aux scores de compatibilité entre un étudiant et une offre. */
@ApplicationScoped
public class CompatibiliteRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @Transactional
    public Optional<Compatibilite> findByEtudiantAndOffre(Long etudiantId, Long offreId) {
        if (etudiantId == null || offreId == null) {
            return Optional.empty();
        }
        List<Compatibilite> found = em.createQuery(
                        "SELECT c FROM Compatibilite c WHERE c.etudiant.id = :eid AND c.offreStage.id = :oid",
                        Compatibilite.class)
                .setParameter("eid", etudiantId)
                .setParameter("oid", offreId)
                .setMaxResults(1)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Transactional
    public Map<Long, Compatibilite> findMapByEtudiantId(Long etudiantId) {
        Map<Long, Compatibilite> result = new LinkedHashMap<>();
        if (etudiantId == null) {
            return result;
        }
        List<Compatibilite> list = em.createQuery(
                        "SELECT c FROM Compatibilite c JOIN FETCH c.offreStage WHERE c.etudiant.id = :eid",
                        Compatibilite.class)
                .setParameter("eid", etudiantId)
                .getResultList();
        for (Compatibilite c : list) {
            if (c.getOffreStage() != null && c.getOffreStage().getId() != null) {
                result.put(c.getOffreStage().getId(), c);
            }
        }
        return result;
    }

    @Transactional
    public Compatibilite save(Compatibilite compatibilite) {
        if (compatibilite.getId() == null) {
            em.persist(compatibilite);
        } else {
            compatibilite = em.merge(compatibilite);
        }
        em.flush();
        return compatibilite;
    }
}
