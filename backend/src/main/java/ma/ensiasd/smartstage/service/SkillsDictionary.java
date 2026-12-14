package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Référentiel des compétences techniques et transversales avec synonymes, catégorie et poids d'importance (1 à 5).
 * Utilisé pour l'extraction depuis les CVs/offres et la pondération du matching.
 */
@ApplicationScoped
public class SkillsDictionary {

    /** Définition immuable d'une compétence dans le dictionnaire. */
    public static final class SkillDefinition {
        private final String nom;
        private final String categorie;
        private final int poids;
        private final List<String> synonymes;
        private final List<Pattern> patterns;

        public SkillDefinition(String nom, String categorie, int poids, String... synonymes) {
            this.nom = nom;
            this.categorie = categorie;
            this.poids = poids;
            List<String> allAliases = new ArrayList<>();
            allAliases.add(nom);
            if (synonymes != null) {
                for (String s : synonymes) {
                    if (s != null && !s.isBlank()) {
                        allAliases.add(s);
                    }
                }
            }
            this.synonymes = Collections.unmodifiableList(allAliases);
            List<Pattern> compiled = new ArrayList<>(allAliases.size());
            for (String alias : allAliases) {
                compiled.add(compileBoundaryPattern(alias));
            }
            this.patterns = Collections.unmodifiableList(compiled);
        }

        public String getNom() {
            return nom;
        }

        public String getCategorie() {
            return categorie;
        }

        public int getPoids() {
            return poids;
        }

        public List<String> getSynonymes() {
            return synonymes;
        }

        boolean matchesNormalized(String normalizedText) {
            for (Pattern p : patterns) {
                if (p.matcher(normalizedText).find()) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final int DEFAULT_CUSTOM_WEIGHT = 2;

    private final List<SkillDefinition> definitions;
    private final Map<String, SkillDefinition> byCanonicalLower;
    private final Map<String, SkillDefinition> byAliasLower;

    public SkillsDictionary() {
        List<SkillDefinition> list = new ArrayList<>();

        // Backend & Langages
        list.add(new SkillDefinition("Java", "BACKEND", 5, "Java SE", "Java 17", "Java 11", "Java 8", "JDK"));
        list.add(new SkillDefinition("Spring Boot", "BACKEND", 5, "SpringBoot", "Spring Framework", "Spring MVC", "Spring Data", "Spring Security"));
        list.add(new SkillDefinition("Jakarta EE", "BACKEND", 4, "Java EE", "J2EE", "JAX-RS", "JPA", "WildFly"));
        list.add(new SkillDefinition("Python", "BACKEND", 5, "Python 3", "Python3"));
        list.add(new SkillDefinition("Django", "BACKEND", 4, "Django REST", "DRF"));
        list.add(new SkillDefinition("FastAPI", "BACKEND", 4));
        list.add(new SkillDefinition("Flask", "BACKEND", 3));
        list.add(new SkillDefinition("Node.js", "BACKEND", 4, "NodeJS", "Node JS"));
        list.add(new SkillDefinition("Express.js", "BACKEND", 3, "ExpressJS", "Express"));
        list.add(new SkillDefinition("NestJS", "BACKEND", 4, "Nest.js"));
        list.add(new SkillDefinition("PHP", "BACKEND", 3, "PHP 8"));
        list.add(new SkillDefinition("Laravel", "BACKEND", 4));
        list.add(new SkillDefinition("Symfony", "BACKEND", 4));
        list.add(new SkillDefinition("C#", "BACKEND", 4, "CSharp"));
        list.add(new SkillDefinition(".NET", "BACKEND", 4, "ASP.NET", "DotNet", ".NET Core", "ASP.NET Core"));
        list.add(new SkillDefinition("C++", "BACKEND", 4, "CPP"));
        list.add(new SkillDefinition("Go", "BACKEND", 3, "Golang"));
        list.add(new SkillDefinition("REST API", "BACKEND", 4, "API REST", "RESTful", "Web Services REST"));
        list.add(new SkillDefinition("GraphQL", "BACKEND", 3));
        list.add(new SkillDefinition("Microservices", "BACKEND", 4, "Architecture Microservices"));

        // Frontend
        list.add(new SkillDefinition("JavaScript", "FRONTEND", 5, "JS", "ECMAScript", "ES6"));
        list.add(new SkillDefinition("TypeScript", "FRONTEND", 4, "TS"));
        list.add(new SkillDefinition("React", "FRONTEND", 5, "React.js", "ReactJS"));
        list.add(new SkillDefinition("Angular", "FRONTEND", 4, "AngularJS"));
        list.add(new SkillDefinition("Vue.js", "FRONTEND", 4, "VueJS", "Vue"));
        list.add(new SkillDefinition("Next.js", "FRONTEND", 3, "NextJS"));
        list.add(new SkillDefinition("HTML/CSS", "FRONTEND", 3, "HTML5", "CSS3", "HTML", "CSS"));
        list.add(new SkillDefinition("Tailwind CSS", "FRONTEND", 3, "TailwindCSS", "Tailwind"));
        list.add(new SkillDefinition("Bootstrap", "FRONTEND", 2));

        // Data & IA
        list.add(new SkillDefinition("SQL", "DATA_IA", 5, "T-SQL", "PL/SQL", "Requêtes SQL"));
        list.add(new SkillDefinition("Machine Learning", "DATA_IA", 5, "Apprentissage Automatique", "ML"));
        list.add(new SkillDefinition("Deep Learning", "DATA_IA", 4, "Réseaux de Neurones", "Neural Networks"));
        list.add(new SkillDefinition("Data Science", "DATA_IA", 4, "Science des Données", "Data Analysis", "Analyse de Données"));
        list.add(new SkillDefinition("Pandas", "DATA_IA", 3));
        list.add(new SkillDefinition("NumPy", "DATA_IA", 3));
        list.add(new SkillDefinition("Scikit-learn", "DATA_IA", 4, "sklearn"));
        list.add(new SkillDefinition("TensorFlow", "DATA_IA", 4));
        list.add(new SkillDefinition("PyTorch", "DATA_IA", 4));
        list.add(new SkillDefinition("NLP", "DATA_IA", 4, "Traitement du Langage Naturel", "LLM", "Generative AI", "IA Générative"));
        list.add(new SkillDefinition("Computer Vision", "DATA_IA", 4, "Vision par Ordinateur", "OpenCV"));
        list.add(new SkillDefinition("Power BI", "DATA_IA", 4, "PowerBI", "DAX"));
        list.add(new SkillDefinition("Tableau", "DATA_IA", 3, "Tableau Software"));
        list.add(new SkillDefinition("Apache Spark", "DATA_IA", 4, "PySpark", "Spark"));
        list.add(new SkillDefinition("Big Data", "DATA_IA", 3, "Hadoop", "Kafka", "Apache Kafka"));
        list.add(new SkillDefinition("ETL", "DATA_IA", 3, "Talend", "Airflow", "Data Pipeline"));

        // Bases de données
        list.add(new SkillDefinition("PostgreSQL", "BDD", 4, "Postgres"));
        list.add(new SkillDefinition("MySQL", "BDD", 4, "MariaDB"));
        list.add(new SkillDefinition("MongoDB", "BDD", 4, "NoSQL"));
        list.add(new SkillDefinition("Oracle", "BDD", 3, "Oracle DB"));
        list.add(new SkillDefinition("Redis", "BDD", 3));
        list.add(new SkillDefinition("Elasticsearch", "BDD", 3, "ELK"));

        // DevOps & Cloud
        list.add(new SkillDefinition("Docker", "DEVOPS_CLOUD", 5, "Docker Compose", "Conteneurisation"));
        list.add(new SkillDefinition("Kubernetes", "DEVOPS_CLOUD", 4, "K8s"));
        list.add(new SkillDefinition("Git", "DEVOPS_CLOUD", 4, "GitHub", "GitLab"));
        list.add(new SkillDefinition("CI/CD", "DEVOPS_CLOUD", 4, "Jenkins", "GitLab CI", "GitHub Actions"));
        list.add(new SkillDefinition("AWS", "DEVOPS_CLOUD", 4, "Amazon Web Services", "EC2", "S3"));
        list.add(new SkillDefinition("Azure", "DEVOPS_CLOUD", 4, "Microsoft Azure"));
        list.add(new SkillDefinition("GCP", "DEVOPS_CLOUD", 3, "Google Cloud", "Google Cloud Platform"));
        list.add(new SkillDefinition("Linux", "DEVOPS_CLOUD", 4, "Ubuntu", "Bash", "Shell"));
        list.add(new SkillDefinition("Terraform", "DEVOPS_CLOUD", 3, "IaC"));
        list.add(new SkillDefinition("Ansible", "DEVOPS_CLOUD", 3));

        // Mobile
        list.add(new SkillDefinition("Flutter", "MOBILE", 4, "Dart"));
        list.add(new SkillDefinition("React Native", "MOBILE", 4));
        list.add(new SkillDefinition("Android", "MOBILE", 4, "Android Studio"));
        list.add(new SkillDefinition("Kotlin", "MOBILE", 4));
        list.add(new SkillDefinition("Swift", "MOBILE", 3, "iOS"));

        // Cybersécurité & Réseaux
        list.add(new SkillDefinition("Cybersécurité", "SECURITE_RESEAUX", 5, "Cybersecurity", "Sécurité Informatique", "SSI"));
        list.add(new SkillDefinition("Pentest", "SECURITE_RESEAUX", 4, "Test d'intrusion", "Ethical Hacking"));
        list.add(new SkillDefinition("OWASP", "SECURITE_RESEAUX", 4, "AppSec"));
        list.add(new SkillDefinition("SIEM", "SECURITE_RESEAUX", 3, "SOC", "Splunk", "Wazuh"));
        list.add(new SkillDefinition("Réseaux", "SECURITE_RESEAUX", 4, "TCP/IP", "Cisco", "CCNA", "Routing", "Switching"));
        list.add(new SkillDefinition("Pare-feu", "SECURITE_RESEAUX", 3, "Firewall", "Fortinet", "pfSense"));

        // Outils, Méthodes & ERP
        list.add(new SkillDefinition("Agile/Scrum", "OUTILS_METHODES", 3, "Scrum", "Agile", "Kanban"));
        list.add(new SkillDefinition("UML", "OUTILS_METHODES", 2, "Merise"));
        list.add(new SkillDefinition("JUnit", "OUTILS_METHODES", 3, "Tests Unitaires", "Mockito"));
        list.add(new SkillDefinition("Maven", "OUTILS_METHODES", 3, "Gradle"));
        list.add(new SkillDefinition("SAP", "OUTILS_METHODES", 4, "ERP", "Odoo"));

        this.definitions = Collections.unmodifiableList(list);
        Map<String, SkillDefinition> canonicalMap = new LinkedHashMap<>();
        Map<String, SkillDefinition> aliasMap = new LinkedHashMap<>();
        for (SkillDefinition def : list) {
            canonicalMap.put(normalize(def.getNom()), def);
            for (String alias : def.getSynonymes()) {
                aliasMap.putIfAbsent(normalize(alias), def);
            }
        }
        this.byCanonicalLower = Collections.unmodifiableMap(canonicalMap);
        this.byAliasLower = Collections.unmodifiableMap(aliasMap);
    }

    public List<SkillDefinition> getAllSkills() {
        return definitions;
    }

    public Optional<SkillDefinition> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String key = normalize(name);
        SkillDefinition direct = byCanonicalLower.get(key);
        if (direct != null) {
            return Optional.of(direct);
        }
        return Optional.ofNullable(byAliasLower.get(key));
    }

    public int getPoids(String skillName) {
        return findByName(skillName).map(SkillDefinition::getPoids).orElse(DEFAULT_CUSTOM_WEIGHT);
    }

    public String getCategorie(String skillName) {
        return findByName(skillName).map(SkillDefinition::getCategorie).orElse("AUTRE");
    }

    /** Extrait les compétences du dictionnaire présentes dans un texte libre (CV ou offre). */
    public Set<String> extractSkills(String text) {
        Set<String> found = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return found;
        }
        String normalized = normalize(text);
        for (SkillDefinition def : definitions) {
            if (def.matchesNormalized(normalized)) {
                found.add(def.getNom());
            }
        }
        return found;
    }

    /** Extrait les définitions de compétences trouvées dans un texte libre. */
    public List<SkillDefinition> extractSkillDefinitions(String text) {
        List<SkillDefinition> found = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return found;
        }
        String normalized = normalize(text);
        for (SkillDefinition def : definitions) {
            if (def.matchesNormalized(normalized)) {
                found.add(def);
            }
        }
        return found;
    }

    /**
     * Analyse le champ texte des compétences stockées (séparées par virgule/point-virgule)
     * et normalise chaque entrée vers le nom canonique du dictionnaire quand il existe.
     */
    public Set<String> parseStoredSkills(String commaSeparated) {
        Set<String> result = new LinkedHashSet<>();
        if (commaSeparated == null || commaSeparated.isBlank()) {
            return result;
        }
        String[] tokens = commaSeparated.split("[,;\\n]+");
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Optional<SkillDefinition> match = findByName(trimmed);
            if (match.isPresent()) {
                result.add(match.get().getNom());
            } else {
                result.add(trimmed);
            }
        }
        return result;
    }

    /** Normalise un nom ou une liste de compétences en noms canoniques. */
    public Set<String> normalizeAll(Collection<String> rawSkills) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawSkills == null) {
            return normalized;
        }
        for (String raw : rawSkills) {
            if (raw != null && !raw.isBlank()) {
                normalized.add(findByName(raw).map(SkillDefinition::getNom).orElse(raw.trim()));
            }
        }
        return normalized;
    }

    static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String lower = input.toLowerCase(Locale.ROOT);
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "");
    }

    private static Pattern compileBoundaryPattern(String alias) {
        String normalizedAlias = normalize(alias);
        String quoted = Pattern.quote(normalizedAlias);
        String prefix = normalizedAlias.startsWith(".") ? "(?<![a-z0-9_+#])" : "(?<![a-z0-9_+#.])";
        return Pattern.compile(prefix + quoted + "(?![a-z0-9_+#]|\\.[a-z0-9])");
    }
}
