package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;

import java.util.List;
import java.util.Optional;

/** Accès JPA au profil virtuel extrait du CV d'un étudiant. */
@ApplicationScoped
public class ProfilVirtuelRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @Transactional
    public Optional<ProfilVirtuel> findByEtudiantId(Long etudiantId) {
        if (etudiantId == null) {
            return Optional.empty();
        }
        List<ProfilVirtuel> found = em.createQuery(
                        "SELECT p FROM ProfilVirtuel p WHERE p.etudiant.id = :eid",
                        ProfilVirtuel.class)
                .setParameter("eid", etudiantId)
                .setMaxResults(1)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Transactional
    public ProfilVirtuel save(ProfilVirtuel profil) {
        if (profil.getId() == null) {
            em.persist(profil);
        } else {
            profil = em.merge(profil);
        }
        em.flush();
        return profil;
    }
}
