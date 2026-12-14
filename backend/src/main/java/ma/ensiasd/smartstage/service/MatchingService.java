package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.dto.CompetenceManquanteDto;
import ma.ensiasd.smartstage.dto.CritereScoreDto;
import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.entity.Compatibilite;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.CompatibiliteRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Moteur de matching multicritère entre le profil d'un étudiant et les offres de stage.
 * - Compétences requises pondérées (poids de base 45%)
 * - Compétences optionnelles pondérées (poids de base 15%)
 * - Adéquation filière / intitulé de l'offre (poids de base 20%)
 * - Similarité texte du CV / description de l'offre (poids de base 20%)
 * Les critères absents d'une offre sont retirés et les poids restants recalculés dynamiquement.
 * Les offres contenant très peu d'informations voient leur score plafonné à 60% et signalé.
 */
@ApplicationScoped
public class MatchingService {

    static final double POIDS_COMPETENCES_REQUISES = 0.45;
    static final double POIDS_COMPETENCES_OPTIONNELLES = 0.15;
    static final double POIDS_FILIERE = 0.20;
    static final double POIDS_TEXTE = 0.20;
    static final double PLAFOND_OFFRE_PAUVRE = 60.0;

    private static final Pattern SENTENCE_SPLIT = Pattern.compile("[.\\n;!?]+");
    private static final Pattern WORD_SPLIT = Pattern.compile("[a-z0-9+#]{2,}");

    private static final List<String> OPTIONAL_MARKERS = List.of(
            "bonus", "apprecie", "appreciee", "appreciees", "apprecies",
            "serait un plus", "un plus", "optionnel", "optionnelle",
            "souhaite", "souhaitee", "souhaitees", "nice to have",
            "atout", "idealement", "bienvenue", "bienvenues", "facultatif"
    );

    private static final Set<String> STOPWORDS = Set.of(
            "le", "la", "les", "un", "une", "des", "du", "de", "d", "et", "ou", "en",
            "dans", "pour", "par", "avec", "sur", "sous", "au", "aux", "ce", "cet", "cette",
            "ces", "son", "sa", "ses", "nous", "vous", "ils", "elles", "qui", "que", "quoi",
            "dont", "est", "sont", "etre", "avoir", "sera", "seront", "fait", "faire",
            "stage", "pfe", "offre", "poste", "mission", "missions", "profil", "equipe",
            "entreprise", "societe", "projet", "projets", "travail", "sein", "cadre",
            "experience", "niveau", "bac", "formation", "ecole", "ingenieur", "master",
            "licence", "recherche", "recherchons", "participer", "participez", "the",
            "and", "for", "with", "from", "that", "this", "your", "our", "are", "you"
    );

    private static final Set<String> GENERIC_FILIERE_WORDS = Set.of(
            "genie", "ingenierie", "master", "licence", "cycle", "ingenieur",
            "filiere", "option", "specialite", "sciences", "technique", "technologies"
    );

    private static final Map<String, Set<String>> DOMAIN_CLUSTERS = buildDomainClusters();

    @Inject
    private SkillsDictionary skillsDictionary;

    @Inject
    private CompatibiliteRepository compatibiliteRepository;

    public MatchingService() {
    }

    public MatchingService(SkillsDictionary skillsDictionary) {
        this.skillsDictionary = skillsDictionary;
    }

    public MatchingService(SkillsDictionary skillsDictionary, CompatibiliteRepository compatibiliteRepository) {
        this.skillsDictionary = skillsDictionary;
        this.compatibiliteRepository = compatibiliteRepository;
    }

    /**
     * Calcule les scores de compatibilité pour toutes les offres par rapport au profil étudiant
     * et persiste/met à jour la table Compatibilite.
     */
    @Transactional
    public List<OffreMatchingDto> evaluerEtSauvegarderTout(
            Etudiant etudiant,
            ProfilVirtuel profil,
            List<OffreStage> offres) {
        Map<Long, Compatibilite> existingByOffre = (etudiant != null && etudiant.getId() != null && compatibiliteRepository != null)
                ? compatibiliteRepository.findMapByEtudiantId(etudiant.getId())
                : Map.of();

        List<OffreMatchingDto> results = new ArrayList<>(offres.size());
        for (OffreStage offre : offres) {
            Compatibilite existing = offre.getId() != null ? existingByOffre.get(offre.getId()) : null;
            OffreMatchingDto dto = evaluerOffre(profil, offre, existing);
            if (etudiant != null && profil != null && compatibiliteRepository != null && offre.getId() != null) {
                sauvegarderCompatibilite(etudiant, offre, existing, dto);
            }
            results.add(dto);
        }
        return results;
    }

    /** Construit le DTO d'une offre sans profil étudiant (scores nuls). */
    public OffreMatchingDto construireOffreSansProfil(OffreStage offre, Compatibilite existing) {
        OffreMatchingDto dto = copierChampsOffre(offre, existing);
        OfferSkillSplit skillSplit = extractOfferSkills(offre);

        List<CompetenceManquanteDto> allOfferSkills = new ArrayList<>();
        for (String skill : skillSplit.required()) {
            allOfferSkills.add(new CompetenceManquanteDto(
                    skill,
                    skillsDictionary.getCategorie(skill),
                    skillsDictionary.getPoids(skill),
                    true));
        }
        for (String skill : skillSplit.optional()) {
            allOfferSkills.add(new CompetenceManquanteDto(
                    skill,
                    skillsDictionary.getCategorie(skill),
                    skillsDictionary.getPoids(skill),
                    false));
        }
        trierManquantes(allOfferSkills);
        dto.setCompetencesManquantes(allOfferSkills);
        dto.setAvertissement("Profil étudiant absent : déposez votre CV ou complétez votre profil pour obtenir votre score personnalisé.");
        return dto;
    }

    /**
     * Évalue la compatibilité d'une offre pour un profil donné (méthode pure utilisable en tests unitaires).
     */
    public OffreMatchingDto evaluerOffre(ProfilVirtuel profil, OffreStage offre, Compatibilite existing) {
        if (profil == null) {
            return construireOffreSansProfil(offre, existing);
        }
        ensureDictionary();

        OffreMatchingDto dto = copierChampsOffre(offre, existing);
        Set<String> studentSkills = resolveStudentSkills(profil);
        OfferSkillSplit offerSkills = extractOfferSkills(offre);

        // 1. Critère : Compétences requises pondérées
        boolean hasRequired = !offerSkills.required().isEmpty();
        Double scoreRequired = null;
        int reqMatchedCount = 0;
        if (hasRequired) {
            int totalWeight = 0;
            int matchedWeight = 0;
            for (String skill : offerSkills.required()) {
                int poids = skillsDictionary.getPoids(skill);
                totalWeight += poids;
                if (studentSkills.contains(skill)) {
                    matchedWeight += poids;
                    reqMatchedCount++;
                }
            }
            scoreRequired = totalWeight > 0 ? round1((matchedWeight * 100.0) / totalWeight) : 0.0;
        }

        // 2. Critère : Compétences optionnelles pondérées
        boolean hasOptional = !offerSkills.optional().isEmpty();
        Double scoreOptional = null;
        int optMatchedCount = 0;
        if (hasOptional) {
            int totalWeight = 0;
            int matchedWeight = 0;
            for (String skill : offerSkills.optional()) {
                int poids = skillsDictionary.getPoids(skill);
                totalWeight += poids;
                if (studentSkills.contains(skill)) {
                    matchedWeight += poids;
                    optMatchedCount++;
                }
            }
            scoreOptional = totalWeight > 0 ? round1((matchedWeight * 100.0) / totalWeight) : 0.0;
        }

        // 3. Critère : Adéquation filière <-> intitulé de l'offre
        boolean hasFiliereCriterion = profil.getFiliere() != null && !profil.getFiliere().isBlank()
                && offre.getTitre() != null && !offre.getTitre().isBlank();
        Double scoreFiliere = hasFiliereCriterion
                ? round1(computeFiliereScore(profil.getFiliere(), offre.getTitre()))
                : null;

        // 4. Critère : Similarité texte CV <-> description offre
        boolean hasTextCriterion = profil.getTexteBrutCv() != null && !profil.getTexteBrutCv().isBlank()
                && offre.getDescription() != null && !offre.getDescription().isBlank();
        Double scoreTexte = hasTextCriterion
                ? round1(computeTextSimilarityScore(profil.getTexteBrutCv(), offre.getDescription()))
                : null;

        // Recalcul dynamique des poids pour les critères présents uniquement
        double activeWeightSum = 0.0;
        if (hasRequired) {
            activeWeightSum += POIDS_COMPETENCES_REQUISES;
        }
        if (hasOptional) {
            activeWeightSum += POIDS_COMPETENCES_OPTIONNELLES;
        }
        if (hasFiliereCriterion) {
            activeWeightSum += POIDS_FILIERE;
        }
        if (hasTextCriterion) {
            activeWeightSum += POIDS_TEXTE;
        }

        double effReq = hasRequired && activeWeightSum > 0 ? POIDS_COMPETENCES_REQUISES / activeWeightSum : 0.0;
        double effOpt = hasOptional && activeWeightSum > 0 ? POIDS_COMPETENCES_OPTIONNELLES / activeWeightSum : 0.0;
        double effFil = hasFiliereCriterion && activeWeightSum > 0 ? POIDS_FILIERE / activeWeightSum : 0.0;
        double effTxt = hasTextCriterion && activeWeightSum > 0 ? POIDS_TEXTE / activeWeightSum : 0.0;

        double rawGlobal = 0.0;
        if (hasRequired) {
            rawGlobal += scoreRequired * effReq;
        }
        if (hasOptional) {
            rawGlobal += scoreOptional * effOpt;
        }
        if (hasFiliereCriterion) {
            rawGlobal += scoreFiliere * effFil;
        }
        if (hasTextCriterion) {
            rawGlobal += scoreTexte * effTxt;
        }
        rawGlobal = round1(rawGlobal);

        // Score combiné compétences (pour compatibilité avec la colonne Compatibilite.scoreCompetences)
        Double scoreCompetences = null;
        if (hasRequired && hasOptional) {
            double compSum = POIDS_COMPETENCES_REQUISES + POIDS_COMPETENCES_OPTIONNELLES;
            scoreCompetences = round1((scoreRequired * POIDS_COMPETENCES_REQUISES
                    + scoreOptional * POIDS_COMPETENCES_OPTIONNELLES) / compSum);
        } else if (hasRequired) {
            scoreCompetences = scoreRequired;
        } else if (hasOptional) {
            scoreCompetences = scoreOptional;
        }

        // Détection d'une offre contenant très peu d'informations -> plafonnement & signalement
        int descLen = offre.getDescription() != null ? offre.getDescription().trim().length() : 0;
        int totalOfferSkills = offerSkills.required().size() + offerSkills.optional().size();
        int activeCount = (hasRequired ? 1 : 0) + (hasOptional ? 1 : 0)
                + (hasFiliereCriterion ? 1 : 0) + (hasTextCriterion ? 1 : 0);

        boolean peuDInfos = (descLen < 120 && totalOfferSkills < 2)
                || descLen < 60
                || (totalOfferSkills == 0 && activeCount <= 1);

        double finalScore = rawGlobal;
        boolean plafonne = false;
        String avertissement = null;
        if (peuDInfos) {
            plafonne = true;
            if (rawGlobal > PLAFOND_OFFRE_PAUVRE) {
                finalScore = PLAFOND_OFFRE_PAUVRE;
                avertissement = "Score plafonné à 60% (score brut " + rawGlobal
                        + "%) : cette offre contient très peu d'informations.";
            } else {
                avertissement = "Offre peu détaillée (plafond de 60% appliqué par prudence).";
            }
        }

        // Compétences présentes et manquantes triées par importance
        List<String> presentes = new ArrayList<>();
        List<CompetenceManquanteDto> manquantes = new ArrayList<>();

        for (String skill : offerSkills.required()) {
            if (studentSkills.contains(skill)) {
                presentes.add(skill);
            } else {
                manquantes.add(new CompetenceManquanteDto(
                        skill,
                        skillsDictionary.getCategorie(skill),
                        skillsDictionary.getPoids(skill),
                        true));
            }
        }
        for (String skill : offerSkills.optional()) {
            if (studentSkills.contains(skill)) {
                presentes.add(skill);
            } else {
                manquantes.add(new CompetenceManquanteDto(
                        skill,
                        skillsDictionary.getCategorie(skill),
                        skillsDictionary.getPoids(skill),
                        false));
            }
        }
        trierManquantes(manquantes);

        // Détail des critères
        List<CritereScoreDto> details = new ArrayList<>();
        details.add(new CritereScoreDto(
                "COMPETENCES_REQUISES",
                "Compétences requises",
                hasRequired,
                round1(POIDS_COMPETENCES_REQUISES * 100),
                round1(effReq * 100),
                scoreRequired,
                hasRequired
                        ? reqMatchedCount + "/" + offerSkills.required().size() + " compétences requises maîtrisées (pondérées par importance)"
                        : "Aucune compétence requise détectée dans l'offre — poids redistribué"));

        details.add(new CritereScoreDto(
                "COMPETENCES_OPTIONNELLES",
                "Compétences optionnelles",
                hasOptional,
                round1(POIDS_COMPETENCES_OPTIONNELLES * 100),
                round1(effOpt * 100),
                scoreOptional,
                hasOptional
                        ? optMatchedCount + "/" + offerSkills.optional().size() + " compétences bonus maîtrisées"
                        : "Aucune compétence optionnelle mentionnée — poids redistribué"));

        details.add(new CritereScoreDto(
                "FILIERE",
                "Adéquation filière / intitulé",
                hasFiliereCriterion,
                round1(POIDS_FILIERE * 100),
                round1(effFil * 100),
                scoreFiliere,
                hasFiliereCriterion
                        ? "Comparaison entre votre filière (« " + profil.getFiliere() + " ») et le titre de l'offre"
                        : "Filière non renseignée — poids redistribué"));

        details.add(new CritereScoreDto(
                "TEXTE_CV",
                "Similarité CV / description",
                hasTextCriterion,
                round1(POIDS_TEXTE * 100),
                round1(effTxt * 100),
                scoreTexte,
                hasTextCriterion
                        ? "Proximité sémantique et lexicale entre le texte de votre CV et la description"
                        : "Texte brut du CV ou description manquant — poids redistribué"));

        dto.setScoreGlobal(finalScore);
        dto.setScoreAvantPlafond(rawGlobal);
        dto.setScoreCompetences(scoreCompetences);
        dto.setScoreCompetencesRequises(scoreRequired);
        dto.setScoreCompetencesOptionnelles(scoreOptional);
        dto.setScoreFiliere(scoreFiliere);
        dto.setScoreTexte(scoreTexte);
        dto.setPlafonne(plafonne);
        dto.setAvertissement(avertissement);
        dto.setCompetencesPresentes(presentes);
        dto.setCompetencesManquantes(manquantes);
        dto.setDetailsCriteres(details);
        return dto;
    }

    /** Sépare les compétences détectées dans l'offre entre requises et optionnelles. */
    OfferSkillSplit extractOfferSkills(OffreStage offre) {
        ensureDictionary();
        Set<String> required = new LinkedHashSet<>();
        Set<String> optional = new LinkedHashSet<>();

        if (offre.getTitre() != null && !offre.getTitre().isBlank()) {
            required.addAll(skillsDictionary.extractSkills(offre.getTitre()));
        }

        if (offre.getDescription() != null && !offre.getDescription().isBlank()) {
            String[] sentences = SENTENCE_SPLIT.split(offre.getDescription());
            for (String sentence : sentences) {
                if (sentence == null || sentence.isBlank()) {
                    continue;
                }
                Set<String> found = skillsDictionary.extractSkills(sentence);
                if (found.isEmpty()) {
                    continue;
                }
                if (isOptionalClause(sentence)) {
                    optional.addAll(found);
                } else {
                    required.addAll(found);
                }
            }
        }
        optional.removeAll(required);
        return new OfferSkillSplit(required, optional);
    }

    double computeFiliereScore(String filiere, String titreOffre) {
        String normFiliere = SkillsDictionary.normalize(filiere);
        String normTitre = SkillsDictionary.normalize(titreOffre);

        Set<String> filiereTokens = tokenizeMeaningful(normFiliere, true);
        Set<String> titreTokens = tokenizeMeaningful(normTitre, false);

        if (filiereTokens.isEmpty() || titreTokens.isEmpty()) {
            return 50.0;
        }

        // Chevauchement lexical direct entre la filière et l'intitulé
        int directMatches = 0;
        for (String token : filiereTokens) {
            if (titreTokens.contains(token) || normTitre.contains(token)) {
                directMatches++;
            }
        }
        double directRatio = (double) directMatches / filiereTokens.size();

        Set<String> studentDomains = detectDomains(normFiliere);
        Set<String> offerDomains = detectDomains(normTitre);

        if (directRatio >= 0.5) {
            return 95.0;
        }

        if (!studentDomains.isEmpty() && !offerDomains.isEmpty()) {
            Set<String> intersection = new HashSet<>(studentDomains);
            intersection.retainAll(offerDomains);
            if (!intersection.isEmpty()) {
                return Math.min(100.0, 82.0 + directRatio * 18.0);
            }
            // Domaines informatiques voisins (ex: DEV <-> DEVOPS_CLOUD ou DATA <-> ERP_BI)
            if (areAdjacentDomains(studentDomains, offerDomains)) {
                return 55.0 + directRatio * 15.0;
            }
            return 20.0;
        }

        if (directMatches > 0) {
            return Math.min(90.0, 65.0 + directRatio * 25.0);
        }
        if (offerDomains.isEmpty()) {
            // Titre très générique sans mot-clé métier identifiable
            return 45.0;
        }
        return 25.0;
    }

    double computeTextSimilarityScore(String cvText, String offerDescription) {
        Map<String, Double> tfCv = buildSublinearTf(cvText);
        Map<String, Double> tfOffer = buildSublinearTf(offerDescription);
        if (tfCv.isEmpty() || tfOffer.isEmpty()) {
            return 0.0;
        }

        double dot = 0.0;
        double normCv = 0.0;
        double normOffer = 0.0;
        double matchedOfferWeight = 0.0;

        for (double v : tfCv.values()) {
            normCv += v * v;
        }
        for (Map.Entry<String, Double> entry : tfOffer.entrySet()) {
            double v = entry.getValue();
            normOffer += v * v;
            Double cvWeight = tfCv.get(entry.getKey());
            if (cvWeight != null) {
                dot += cvWeight * v;
                matchedOfferWeight += v;
            }
        }

        double denom = Math.sqrt(normCv) * Math.sqrt(normOffer);
        double cosine = denom > 0.0 ? dot / denom : 0.0;
        double totalOfferWeight = tfOffer.values().stream().mapToDouble(Double::doubleValue).sum();
        double offerCoverage = totalOfferWeight > 0.0 ? matchedOfferWeight / totalOfferWeight : 0.0;

        double combined = 0.55 * cosine + 0.45 * offerCoverage;
        return Math.min(100.0, combined * 140.0);
    }

    private Set<String> resolveStudentSkills(ProfilVirtuel profil) {
        ensureDictionary();
        if (profil.getCompetences() != null && !profil.getCompetences().isBlank()) {
            return skillsDictionary.parseStoredSkills(profil.getCompetences());
        }
        return skillsDictionary.extractSkills(profil.getTexteBrutCv());
    }

    private void sauvegarderCompatibilite(
            Etudiant etudiant,
            OffreStage offre,
            Compatibilite existing,
            OffreMatchingDto dto) {
        Compatibilite comp = existing != null ? existing : new Compatibilite();
        if (comp.getId() == null) {
            comp.setEtudiant(etudiant);
            comp.setOffreStage(offre);
        }
        if (comp.getStatut() == null || comp.getStatut().isBlank()) {
            comp.setStatut("NON_POSTULE");
        }
        comp.setScoreGlobal(dto.getScoreGlobal());
        comp.setScoreCompetences(dto.getScoreCompetences());
        comp.setScoreFiliere(dto.getScoreFiliere());
        comp.setScoreTexte(dto.getScoreTexte());
        String manquantesStr = dto.getCompetencesManquantes().stream()
                .map(CompetenceManquanteDto::getNom)
                .collect(Collectors.joining(", "));
        comp.setCompetencesManquantes(manquantesStr);
        compatibiliteRepository.save(comp);
    }

    private OffreMatchingDto copierChampsOffre(OffreStage offre, Compatibilite existing) {
        OffreMatchingDto dto = new OffreMatchingDto();
        dto.setId(offre.getId());
        dto.setTitre(offre.getTitre());
        dto.setEntreprise(offre.getEntreprise());
        dto.setVille(offre.getVille());
        dto.setDescription(offre.getDescription());
        dto.setUrlUnique(offre.getUrlUnique());
        dto.setEmailContact(offre.getEmailContact());
        dto.setSource(offre.getSource());
        dto.setDatePublication(offre.getDatePublication());
        if (existing != null) {
            dto.setStatut(existing.getStatut());
            dto.setDatePostulation(existing.getDatePostulation());
        }
        return dto;
    }

    private static void trierManquantes(List<CompetenceManquanteDto> list) {
        list.sort(Comparator
                .comparing(CompetenceManquanteDto::isRequise).reversed()
                .thenComparing(Comparator.comparingInt(CompetenceManquanteDto::getPoids).reversed())
                .thenComparing(CompetenceManquanteDto::getNom, String.CASE_INSENSITIVE_ORDER));
    }

    private static boolean isOptionalClause(String sentence) {
        String norm = SkillsDictionary.normalize(sentence);
        for (String marker : OPTIONAL_MARKERS) {
            if (norm.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, Double> buildSublinearTf(String text) {
        Map<String, Integer> counts = new HashMap<>();
        String normalized = SkillsDictionary.normalize(text);
        Matcher matcher = WORD_SPLIT.matcher(normalized);
        while (matcher.find()) {
            String token = matcher.group();
            if (!STOPWORDS.contains(token)) {
                counts.merge(token, 1, Integer::sum);
            }
        }
        Map<String, Double> tf = new HashMap<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            tf.put(entry.getKey(), 1.0 + Math.log(entry.getValue()));
        }
        return tf;
    }

    private static Set<String> tokenizeMeaningful(String normalizedText, boolean excludeGenericFiliere) {
        Set<String> tokens = new LinkedHashSet<>();
        Matcher matcher = WORD_SPLIT.matcher(normalizedText);
        while (matcher.find()) {
            String token = matcher.group();
            if (STOPWORDS.contains(token)) {
                continue;
            }
            if (excludeGenericFiliere && GENERIC_FILIERE_WORDS.contains(token)) {
                continue;
            }
            tokens.add(token);
        }
        return tokens;
    }

    private static Set<String> detectDomains(String normalizedText) {
        Set<String> domains = new LinkedHashSet<>();
        for (Map.Entry<String, Set<String>> entry : DOMAIN_CLUSTERS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (containsKeyword(normalizedText, keyword)) {
                    domains.add(entry.getKey());
                    break;
                }
            }
        }
        return domains;
    }

    private static boolean containsKeyword(String text, String keyword) {
        Pattern pattern = Pattern.compile("(?<![a-z0-9_+#.])" + Pattern.quote(keyword) + "(?![a-z0-9_+#.])");
        return pattern.matcher(text).find();
    }

    private static boolean areAdjacentDomains(Set<String> a, Set<String> b) {
        if ((a.contains("DEV") && (b.contains("RESEAUX_CLOUD") || b.contains("ERP_BI") || b.contains("DATA_IA")))
                || (b.contains("DEV") && (a.contains("RESEAUX_CLOUD") || a.contains("ERP_BI") || a.contains("DATA_IA")))) {
            return true;
        }
        return (a.contains("DATA_IA") && b.contains("ERP_BI"))
                || (b.contains("DATA_IA") && a.contains("ERP_BI"));
    }

    private static Map<String, Set<String>> buildDomainClusters() {
        Map<String, Set<String>> map = new LinkedHashMap<>();
        map.put("DEV", Set.of(
                "genie logiciel", "developpement", "developpeur", "software", "informatique",
                "full-stack", "fullstack", "full stack", "backend", "frontend", "web",
                "java", "jakarta ee", "spring", "react", "angular", "vue", "node",
                "laravel", "symfony", "php", ".net", "c#", "mobile", "flutter", "android",
                "kotlin", "swift", "ios", "qa", "automatisation tests"
        ));
        map.put("DATA_IA", Set.of(
                "data", "ia", "intelligence artificielle", "machine learning", "deep learning",
                "big data", "nlp", "llm", "computer vision", "analytics", "data scientist",
                "data analyst", "data engineer", "spark", "statistique", "scoring"
        ));
        map.put("CYBER", Set.of(
                "cybersecurite", "securite", "pentest", "soc", "siem", "owasp", "ssi",
                "audit applicatif", "pare-feu"
        ));
        map.put("RESEAUX_CLOUD", Set.of(
                "reseaux", "telecom", "cloud", "devops", "systemes", "infrastructure",
                "linux", "aws", "azure", "gcp", "kubernetes", "docker", "ci/cd", "administrateur"
        ));
        map.put("EMBEDDED_IOT", Set.of(
                "embarque", "embarques", "iot", "temps reel", "c++", "robotique", "capteurs"
        ));
        map.put("ERP_BI", Set.of(
                "miage", "erp", "sap", "odoo", "business intelligence", "power bi",
                "tableau", "bi", "consultant fonctionnel", "systemes d information"
        ));
        return map;
    }

    private void ensureDictionary() {
        if (skillsDictionary == null) {
            skillsDictionary = new SkillsDictionary();
        }
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    record OfferSkillSplit(Set<String> required, Set<String> optional) {
    }
}
