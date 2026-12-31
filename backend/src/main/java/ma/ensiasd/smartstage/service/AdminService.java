package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.dto.CompetenceManquanteDto;
import ma.ensiasd.smartstage.dto.CritereScoreDto;
import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.entity.*;
import ma.ensiasd.smartstage.repository.*;

import java.util.*;
import java.util.stream.Collectors;

/** Statistiques, audit et modération de l'espace administrateur. */
@ApplicationScoped
public class AdminService {

    private static final String ETUDIANTS =
            "SELECT e FROM Etudiant e WHERE e.role IS NULL OR e.role <> 'ADMIN' ORDER BY e.id";

    @PersistenceContext(unitName = "smartstagePU")
    private EntityManager em;

    @Inject private SkillsDictionary dictionary;
    @Inject private MatchingService matchingService;
    @Inject private MatchingConfigRepository configRepository;
    @Inject private ProfilVirtuelRepository profilRepository;
    @Inject private OffreStageRepository offreRepository;
    @Inject private EtudiantRepository etudiantRepository;
    @Inject private CompatibiliteRepository compatibiliteRepository;
    @Inject private AdminGeminiService gemini;

    @Transactional
    public Map<String, Object> stats() {
        List<OffreStage> offres = offreRepository.findAllOrderByDateDesc();
        Map<String, Integer> marche = new HashMap<>();
        Map<String, Integer> sources = new TreeMap<>();
        Map<String, Integer> villes = new TreeMap<>();
        for (OffreStage o : offres) {
            String texte = o.getTitre() + ". " + Objects.toString(o.getDescription(), "");
            dictionary.extractSkills(texte).forEach(s -> marche.merge(s, 1, Integer::sum));
            sources.merge(Objects.toString(o.getSource(), "inconnue"), 1, Integer::sum);
            villes.merge(Objects.toString(o.getVille(), "Non précisée"), 1, Integer::sum);
        }
        Map<String, Integer> maitrisees = new HashMap<>();
        em.createQuery("SELECT p.competences FROM ProfilVirtuel p WHERE p.competences IS NOT NULL",
                        String.class).getResultList()
                .forEach(c -> dictionary.parseStoredSkills(c).forEach(s -> maitrisees.merge(s, 1, Integer::sum)));

        List<Map<String, Object>> top = marche.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(10)
                .map(e -> map("nom", e.getKey(), "marche", e.getValue(),
                        "etudiants", maitrisees.getOrDefault(e.getKey(), 0)))
                .toList();

        Double moyenne = em.createQuery("SELECT AVG(c.scoreGlobal) FROM Compatibilite c", Double.class)
                .getSingleResult();
        String cle = System.getenv("GEMINI_API_KEY");
        return map("etudiants", (long) etudiants().size(),
                "offres", (long) offres.size(),
                "compatibilites", em.createQuery("SELECT COUNT(c) FROM Compatibilite c", Long.class)
                        .getSingleResult(),
                "scoreMoyen", moyenne == null ? null : Math.round(moyenne * 10) / 10.0,
                "profils", em.createQuery("SELECT COUNT(p) FROM ProfilVirtuel p", Long.class).getSingleResult(),
                "competences", top,
                "sources", sources,
                "villes", villes,
                "gemini", cle != null && !cle.isBlank() ? "active" : "fallback");
    }

    public Map<String, Object> config() {
        MatchingConfig c = configRepository.lire().orElse(new MatchingConfig(60, 20, 20));
        return map("alpha", c.getAlpha(), "beta", c.getBeta(), "gamma", c.getGamma());
    }

    public Map<String, Object> enregistrerConfig(int alpha, int beta, int gamma) {
        if (alpha < 0 || beta < 0 || gamma < 0 || (long) alpha + beta + gamma != 100) {
            throw new IllegalArgumentException("Les poids doivent être positifs et totaliser 100 %.");
        }
        configRepository.save(new MatchingConfig(alpha, beta, gamma));
        return config();
    }

    public Map<String, Object> recalculer() {
        List<OffreStage> offres = offreRepository.findAllOrderByDateDesc();
        int etudiants = 0;
        for (Etudiant e : etudiants()) {
            ProfilVirtuel profil = profilRepository.findByEtudiantId(e.getId()).orElse(null);
            if (profil != null) {
                matchingService.evaluerEtSauvegarderTout(e, profil, offres);
                etudiants++;
            }
        }
        return map("etudiants", etudiants, "paires", etudiants * offres.size());
    }

    public Map<String, Object> audit(Long etudiantId, Long offreId) {
        OffreMatchingDto dto = evaluer(etudiantId, offreId);
        String formule = dto.getDetailsCriteres().stream()
                .filter(CritereScoreDto::isActif)
                .map(d -> d.getPoidsEffectif() + "% × " + d.getScore())
                .collect(Collectors.joining(" + "))
                + " = " + dto.getScoreAvantPlafond() + "%"
                + (dto.isPlafonne() ? " (plafond 60% → " + dto.getScoreGlobal() + "%)" : "");
        return map("resultat", dto, "formule", formule, "poids", config());
    }

    /** N'envoie à Gemini ni nom, ni email, ni texte du CV. */
    public Map<String, Object> expliquer(Long etudiantId, Long offreId) {
        OffreMatchingDto dto = evaluer(etudiantId, offreId);
        String presentes = liste(dto.getCompetencesPresentes());
        String manquantes = liste(dto.getCompetencesManquantes().stream()
                .map(CompetenceManquanteDto::getNom).toList());
        String resume = "Offre : " + dto.getTitre() + "\nScore global : " + dto.getScoreGlobal()
                + "%\nCompétences : " + dto.getScoreCompetences() + "\nTexte CV : " + dto.getScoreTexte()
                + "\nFilière : " + dto.getScoreFiliere() + "\nCompétences communes : " + presentes
                + "\nCompétences manquantes : " + manquantes;
        Optional<String> ia = gemini.generer("Explique pédagogiquement en français, en 150 mots maximum et "
                + "sans Markdown, ce score de compatibilité stage (null = critère absent), puis donne 3 conseils "
                + "pour améliorer le CV. N'invente aucune expérience. Données :\n" + resume);
        String secours = "Score de " + dto.getScoreGlobal() + "%. Points forts : " + presentes
                + ". À renforcer : " + manquantes + ". Conseils : mettez en avant les projets utilisant vos "
                + "compétences communes, ajoutez au CV celles que vous possédez réellement parmi les "
                + "manquantes, et reprenez le vocabulaire de l'offre.";
        return map("explication", ia.orElse(secours), "source", ia.isPresent() ? "gemini" : "fallback");
    }

    @Transactional
    public OffreStage ajouterOffre(String titre, String entreprise, String ville, String description,
                                   String url, String email) {
        if (vide(titre) || vide(entreprise)) {
            throw new IllegalArgumentException("Le titre et l'entreprise sont obligatoires.");
        }
        String lien = vide(url) ? "https://smartstage.local/offres/admin-" + UUID.randomUUID() : url.trim();
        if (!lien.matches("(?i)https?://.+")) {
            throw new IllegalArgumentException("L'URL doit commencer par http:// ou https://.");
        }
        verifier(titre, 200);
        verifier(entreprise, 150);
        verifier(ville, 100);
        verifier(lien, 500);
        verifier(email, 180);
        if (offreRepository.existsByUrlUnique(lien)) {
            throw new IllegalStateException("Une offre avec cette URL existe déjà.");
        }
        OffreStage o = new OffreStage();
        o.setTitre(titre.trim());
        o.setEntreprise(entreprise.trim());
        o.setVille(vide(ville) ? null : ville.trim());
        o.setDescription(description);
        o.setUrlUnique(lien);
        o.setEmailContact(vide(email) ? null : email.trim());
        o.setSource("admin");
        return offreRepository.save(o);
    }

    /** Supprimer une offre efface ses compatibilités, donc l'historique des candidatures liées. */
    @Transactional
    public void supprimerOffre(Long id, boolean force) {
        OffreStage offre = em.find(OffreStage.class, id);
        if (offre == null) {
            throw new NoSuchElementException("Offre introuvable");
        }
        long candidatures = em.createQuery("SELECT COUNT(c) FROM Compatibilite c WHERE c.offreStage.id = :id "
                        + "AND c.datePostulation IS NOT NULL", Long.class)
                .setParameter("id", id).getSingleResult();
        if (candidatures > 0 && !force) {
            throw new IllegalStateException(candidatures + " candidature(s) liée(s) à cette offre seront "
                    + "supprimées de l'historique.");
        }
        em.createQuery("DELETE FROM Compatibilite c WHERE c.offreStage.id = :id")
                .setParameter("id", id).executeUpdate();
        em.remove(offre);
    }

    @Transactional
    public List<Map<String, Object>> vueEtudiants() {
        return etudiants().stream().map(e -> {
            ProfilVirtuel p = profilRepository.findByEtudiantId(e.getId()).orElse(null);
            return map("id", e.getId(), "nom", e.getNom(), "prenom", e.getPrenom(), "email", e.getEmail(),
                    "filiere", p == null ? null : p.getFiliere(),
                    "niveau", p == null ? null : p.getNiveauEtudes(),
                    "competences", p == null ? null : p.getCompetences());
        }).toList();
    }

    private List<Etudiant> etudiants() {
        return em.createQuery(ETUDIANTS, Etudiant.class).getResultList();
    }

    private OffreMatchingDto evaluer(Long etudiantId, Long offreId) {
        if (etudiantId == null || offreId == null || etudiantRepository.findById(etudiantId).isEmpty()) {
            throw new NoSuchElementException("Étudiant ou offre introuvable");
        }
        OffreStage offre = offreRepository.findById(offreId)
                .orElseThrow(() -> new NoSuchElementException("Offre introuvable"));
        ProfilVirtuel profil = profilRepository.findByEtudiantId(etudiantId)
                .orElseThrow(() -> new NoSuchElementException("Cet étudiant n'a pas encore de profil"));
        return matchingService.evaluerOffre(profil, offre,
                compatibiliteRepository.findByEtudiantAndOffre(etudiantId, offreId).orElse(null));
    }

    private static String liste(List<String> valeurs) {
        return valeurs.isEmpty() ? "aucune" : String.join(", ", valeurs);
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static void verifier(String s, int max) {
        if (s != null && s.trim().length() > max) {
            throw new IllegalArgumentException("Champ trop long (" + max + " caractères maximum).");
        }
    }

    private static Map<String, Object> map(Object... paires) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < paires.length; i += 2) {
            if (paires[i + 1] != null) {
                m.put((String) paires[i], paires[i + 1]);
            }
        }
        return m;
    }
}
