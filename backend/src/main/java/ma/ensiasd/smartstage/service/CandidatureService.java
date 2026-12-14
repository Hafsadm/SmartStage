
package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;

import ma.ensiasd.smartstage.entity.Compatibilite;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@ApplicationScoped
public class CandidatureService {

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager entityManager;

    public static final String STATUT_POSTULE = "POSTULE";

    // Enregistrement d'une candidature

    @Transactional
    public CandidatureResult postuler(
            Long etudiantId,
            Long offreId,
            String lettre) {

        // 1. Verification des informations

        if (etudiantId == null || etudiantId <= 0
                || offreId == null || offreId <= 0) {

            throw new IllegalArgumentException(
                    "Identifiants invalides"
            );
        }

        if (lettre == null || lettre.isBlank()) {

            throw new IllegalArgumentException(
                    "La lettre de motivation est obligatoire"
            );
        }

        // 2. Recherche de la compatibilite

        List<Compatibilite> resultats =
                entityManager.createQuery(
                    """
                    SELECT c FROM Compatibilite c
                    WHERE c.etudiant.id = :etudiantId
                    AND c.offreStage.id = :offreId
                    """,
                    Compatibilite.class
                )
                .setParameter("etudiantId", etudiantId)
                .setParameter("offreId", offreId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        // 3. Verification de l'existence

        if (resultats.isEmpty()) {

            throw new NoSuchElementException(
                    "Compatibilite introuvable"
            );
        }

        Compatibilite compatibilite = resultats.get(0);

        // 4. Eviter une double candidature

        if (compatibilite.getDatePostulation() == null) {

            compatibilite.setLettreMotivation(
                    lettre.strip()
            );

            compatibilite.setStatut(STATUT_POSTULE);

            compatibilite.setDatePostulation(
                    LocalDateTime.now()
            );
        }

        // 5. Retourner les informations utiles

        return new CandidatureResult(
                compatibilite.getId(),
                compatibilite.getStatut(),
                compatibilite.getDatePostulation()
        );
    }

    // Recuperation de l'historique des candidatures

    @Transactional
    public List<HistoriqueResult> getHistorique(
            Long etudiantId) {

        // 1. Verification de l'identifiant

        if (etudiantId == null || etudiantId <= 0) {

            throw new IllegalArgumentException(
                    "Identifiant etudiant invalide"
            );
        }

        // 2. Recuperation des candidatures

        List<Compatibilite> candidatures =
                entityManager.createQuery(
                    """
                    SELECT c FROM Compatibilite c
                    JOIN FETCH c.offreStage
                    WHERE c.etudiant.id = :etudiantId
                    AND c.datePostulation IS NOT NULL
                    ORDER BY c.datePostulation DESC, c.id DESC
                    """,
                    Compatibilite.class
                )
                .setParameter("etudiantId", etudiantId)
                .getResultList();

        // 3. Transformation des entites en DTO

        return candidatures.stream()
                .map(c -> new HistoriqueResult(
                        c.getId(),
                        c.getOffreStage().getId(),
                        c.getOffreStage().getTitre(),
                        c.getOffreStage().getEntreprise(),
                        c.getDatePostulation().toString(),
                        c.getStatut()
                ))
                .toList();
    }

    // DTO pour la confirmation de candidature

    public record CandidatureResult(
            Long id,
            String statut,
            LocalDateTime datePostulation
    ) {}

    // DTO pour l'historique des candidatures

    public record HistoriqueResult(
            Long id,
            Long offreId,
            String intitule,
            String entreprise,
            String dateCandidature,
            String statut
    ) {}
}
