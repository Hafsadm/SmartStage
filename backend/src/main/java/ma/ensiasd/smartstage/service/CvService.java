package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extraction de texte PDF (PDFBox) et analyse par regex / SkillsDictionary du CV étudiant. */
@ApplicationScoped
public class CvService {

    public static final int MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    private static final Pattern NIVEAU_PATTERN = Pattern.compile(
            "(?i)\\b(bac\\s*\\+\\s*[2-5]|cycle\\s+d['’]?ingenieur|ingenieur\\s+d['’]?etat|"
                    + "master\\s*[12]?|licence(?:\\s+professionnelle)?|dut|bts|deug|deust)\\b");

    private static final Map<Pattern, String> FILIERE_PATTERNS = buildFilierePatterns();

    @Inject
    private SkillsDictionary skillsDictionary;

    @Inject
    private EtudiantRepository etudiantRepository;

    @Inject
    private ProfilVirtuelRepository profilVirtuelRepository;

    public CvService() {
    }

    public CvService(
            SkillsDictionary skillsDictionary,
            EtudiantRepository etudiantRepository,
            ProfilVirtuelRepository profilVirtuelRepository) {
        this.skillsDictionary = skillsDictionary;
        this.etudiantRepository = etudiantRepository;
        this.profilVirtuelRepository = profilVirtuelRepository;
    }

    @Transactional
    public ProfilVirtuel analyserEtSauvegarderCv(Long etudiantId, byte[] pdfBytes, String fileName) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Le fichier CV est vide.");
        }
        if (pdfBytes.length > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Le fichier PDF dépasse la taille maximale de 5 Mo.");
        }
        if (!isPdfSignature(pdfBytes)) {
            throw new IllegalArgumentException("Seuls les fichiers PDF valides sont acceptés.");
        }
        if (fileName != null && !fileName.isBlank() && !fileName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Extension invalide : veuillez déposer un fichier .pdf.");
        }

        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new IllegalArgumentException("Étudiant introuvable."));

        String texte = extraireTextePdf(pdfBytes);
        if (texte.isBlank()) {
            throw new IllegalArgumentException("Impossible d'extraire du texte exploitable depuis ce PDF.");
        }

        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId)
                .orElseGet(() -> {
                    ProfilVirtuel p = new ProfilVirtuel();
                    p.setEtudiant(etudiant);
                    return p;
                });

        profil.setTexteBrutCv(texte);
        String email = extraireEmail(texte);
        profil.setEmailExtrait(email != null ? email : etudiant.getEmail());

        String niveau = extraireNiveauEtudes(texte);
        if (niveau != null) {
            profil.setNiveauEtudes(niveau);
        }

        String filiere = extraireFiliere(texte);
        if (filiere != null) {
            profil.setFiliere(filiere);
        }

        ensureDictionary();
        Set<String> skills = skillsDictionary.extractSkills(texte);
        if (!skills.isEmpty()) {
            profil.setCompetences(String.join(", ", skills));
        }

        return profilVirtuelRepository.save(profil);
    }

    public String extraireTextePdf(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            return text != null ? text.replace("\r\n", "\n").trim() : "";
        } catch (IOException e) {
            throw new IllegalArgumentException("Fichier PDF corrompu ou illisible.", e);
        }
    }

    public static String extraireEmail(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = EMAIL_PATTERN.matcher(text);
        return matcher.find() ? matcher.group().trim().toLowerCase() : null;
    }

    public static String extraireNiveauEtudes(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String norm = SkillsDictionary.normalize(text);
        Matcher matcher = NIVEAU_PATTERN.matcher(norm);
        if (!matcher.find()) {
            return null;
        }
        String raw = matcher.group(1).replaceAll("\\s+", " ").trim();
        if (raw.startsWith("bac")) {
            return raw.replace(" ", "").replace("bac+", "Bac+");
        }
        if (raw.contains("ingenieur")) {
            return "Bac+5 (Cycle Ingénieur)";
        }
        if (raw.startsWith("master")) {
            return "Bac+5 (Master)";
        }
        if (raw.startsWith("licence")) {
            return "Bac+3 (Licence)";
        }
        return raw.toUpperCase();
    }

    public static String extraireFiliere(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String norm = SkillsDictionary.normalize(text);
        for (Map.Entry<Pattern, String> entry : FILIERE_PATTERNS.entrySet()) {
            if (entry.getKey().matcher(norm).find()) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static boolean isPdfSignature(byte[] bytes) {
        if (bytes.length < 5) {
            return false;
        }
        String header = new String(bytes, 0, 5, StandardCharsets.US_ASCII);
        return "%PDF-".equals(header);
    }

    private static Map<Pattern, String> buildFilierePatterns() {
        Map<Pattern, String> map = new LinkedHashMap<>();
        map.put(Pattern.compile("\\b(genie logiciel|ingenierie logicielle|software engineering|developpement logiciel)\\b"),
                "Génie Logiciel");
        map.put(Pattern.compile("\\b(data science|science des donnees|intelligence artificielle|big data|machine learning)\\b"),
                "Data Science & Intelligence Artificielle");
        map.put(Pattern.compile("\\b(cybersecurite|securite informatique|securite des systemes|ssi)\\b"),
                "Cybersécurité");
        map.put(Pattern.compile("\\b(reseaux|telecommunications|cloud computing|devops|systemes et reseaux)\\b"),
                "Réseaux, Systèmes & Cloud");
        map.put(Pattern.compile("\\b(systemes embarques|informatique industrielle|iot|robotique)\\b"),
                "Systèmes Embarqués & IoT");
        map.put(Pattern.compile("\\b(miage|business intelligence|systemes d['’ ]information|erp)\\b"),
                "MIAGE / Systèmes d'Information & BI");
        map.put(Pattern.compile("\\b(genie informatique|informatique|sciences informatiques)\\b"),
                "Génie Informatique");
        return map;
    }

    private void ensureDictionary() {
        if (skillsDictionary == null) {
            skillsDictionary = new SkillsDictionary();
        }
    }
}
