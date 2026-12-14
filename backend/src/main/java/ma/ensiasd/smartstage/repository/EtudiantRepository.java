package ma.ensiasd.smartstage.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.Etudiant;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Accès JPA au compte étudiant. */
@ApplicationScoped
public class EtudiantRepository {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @Transactional
    public Optional<Etudiant> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Etudiant.class, id));
    }

    @Transactional
    public Optional<Etudiant> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        List<Etudiant> found = em.createQuery(
                        "SELECT e FROM Etudiant e WHERE e.email = :email", Etudiant.class)
                .setParameter("email", normalized)
                .setMaxResults(1)
                .getResultList();
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Transactional
    public Etudiant save(Etudiant etudiant) {
        if (etudiant.getId() == null) {
            em.persist(etudiant);
        } else {
            etudiant = em.merge(etudiant);
        }
        em.flush();
        return etudiant;
    }
}
