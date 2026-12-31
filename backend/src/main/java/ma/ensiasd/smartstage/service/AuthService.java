package ma.ensiasd.smartstage.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import ma.ensiasd.smartstage.dto.ConnexionRequest;
import ma.ensiasd.smartstage.dto.ConnexionResponse;
import ma.ensiasd.smartstage.dto.EtudiantResponse;
import ma.ensiasd.smartstage.dto.InscriptionRequest;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.exception.AuthException;
import ma.ensiasd.smartstage.repository.EtudiantRepository;

import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Inscription et connexion étudiant.
 * Mot de passe : PBKDF2-HMAC-SHA256 (sel aléatoire).
 * Session : JWT HS signé avec JWT_SECRET.
 */
@ApplicationScoped
public class AuthService {

    static final int ITERATIONS = 210_000;

    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private static final String HASH_PREFIX =
            "pbkdf2-sha256";

    private static final Duration DUREE_TOKEN =
            Duration.ofHours(24);

    private static final String SECRET_PAR_DEFAUT =
            "change-me-dev-secret-at-least-32-characters-long";

    private static final Pattern EMAIL =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SecureRandom random =
            new SecureRandom();

    @Inject
    private EtudiantRepository etudiantRepository;

    private SecretKey signingKey;
    private String dummyHash;

    @PostConstruct
    void init() {

        String secret = System.getenv("JWT_SECRET");

        if (secret == null
                || secret.isBlank()
                || SECRET_PAR_DEFAUT.equals(secret)) {

            throw new IllegalStateException(
                    "Une cle JWT_SECRET securisee est obligatoire."
            );
        }

        byte[] secretBytes =
                secret.getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < 32) {

            throw new IllegalStateException(
                    "JWT_SECRET doit contenir au moins 32 octets."
            );
        }

        this.signingKey =
                io.jsonwebtoken.security.Keys
                        .hmacShaKeyFor(secretBytes);

        this.dummyHash =
                hashMotDePasse("timing-safe-placeholder");
    }

    // Inscription

    @Transactional
    public EtudiantResponse register(
            InscriptionRequest request) {

        validerInscription(request);

        String email =
                normaliserEmail(request.getEmail());

        if (etudiantRepository.findByEmail(email).isPresent()) {

            throw AuthException.emailDejaUtilise();
        }

        Etudiant etudiant = new Etudiant();

        etudiant.setNom(request.getNom().trim());

        etudiant.setPrenom(request.getPrenom().trim());

        etudiant.setEmail(email);

        etudiant.setMotDePasseHash(
                hashMotDePasse(request.getMotDePasse())
        );

        return EtudiantResponse.from(
                etudiantRepository.save(etudiant)
        );
    }

    // Connexion

    @Transactional
    public ConnexionResponse login(
            ConnexionRequest request) {

        if (request == null
                || request.getEmail() == null
                || request.getMotDePasse() == null
                || request.getEmail().isBlank()
                || request.getMotDePasse().isBlank()) {

            throw AuthException.identifiantsInvalides();
        }

        Optional<Etudiant> found =
                etudiantRepository.findByEmail(
                        request.getEmail()
                );

        String hash = found
                .map(Etudiant::getMotDePasseHash)
                .orElse(dummyHash);

        boolean passwordOk =
                verifyMotDePasse(
                        request.getMotDePasse(),
                        hash
                );

        if (found.isEmpty() || !passwordOk) {

            throw AuthException.identifiantsInvalides();
        }

        Etudiant etudiant = found.get();

        return new ConnexionResponse(
                genererToken(etudiant),
                EtudiantResponse.from(etudiant)
        );
    }

    /**
     * Format stocké :
     * pbkdf2-sha256$iterations$saltBase64$hashBase64
     */
    String hashMotDePasse(String motDePasse) {

        byte[] salt = new byte[SALT_BYTES];

        random.nextBytes(salt);

        char[] chars = motDePasse.toCharArray();

        try {

            byte[] hash =
                    pbkdf2(chars, salt, ITERATIONS);

            return HASH_PREFIX + "$" + ITERATIONS + "$"
                    + Base64.getEncoder()
                            .encodeToString(salt) + "$"
                    + Base64.getEncoder()
                            .encodeToString(hash);

        } finally {

            Arrays.fill(chars, '\0');
        }
    }

    // Verification du mot de passe

    boolean verifyMotDePasse(
            String motDePasse,
            String stored) {

        if (motDePasse == null || stored == null) {

            return false;
        }

        String[] parts = stored.split("\\$", 4);

        if (parts.length != 4
                || !HASH_PREFIX.equals(parts[0])) {

            return false;
        }

        int iterations;
        byte[] salt;
        byte[] expected;

        try {

            iterations = Integer.parseInt(parts[1]);

            if (iterations < 1
                    || iterations > 5_000_000) {

                return false;
            }

            salt = Base64.getDecoder()
                    .decode(parts[2]);

            expected = Base64.getDecoder()
                    .decode(parts[3]);

        } catch (IllegalArgumentException e) {

            return false;
        }

        char[] chars = motDePasse.toCharArray();

        try {

            byte[] actual =
                    pbkdf2(chars, salt, iterations);

            return MessageDigest.isEqual(
                    actual,
                    expected
            );

        } catch (IllegalStateException e) {

            return false;

        } finally {

            Arrays.fill(chars, '\0');
        }
    }

    // Generation du JWT

    String genererToken(Etudiant etudiant) {

        Instant now = Instant.now();

        return Jwts.builder()

                .subject(
                        Long.toString(etudiant.getId())
                )

                .claim("email", etudiant.getEmail())

                .claim("nom", etudiant.getNom())

                .claim("prenom", etudiant.getPrenom())

                .claim("role", "ADMIN".equals(etudiant.getRole()) ? "ADMIN" : "ETUDIANT")

                .issuedAt(Date.from(now))

                .expiration(
                        Date.from(now.plus(DUREE_TOKEN))
                )

                .signWith(signingKey)

                .compact();
    }

    // NOUVELLE METHODE : validation du JWT

    public Long validerToken(String token) {

        // 1. Verification de la presence du token

        if (token == null || token.isBlank()) {

            throw new IllegalArgumentException(
                    "Token obligatoire"
            );
        }

        // 2. Verification cryptographique du JWT

        Claims claims = Jwts.parser()

                .verifyWith(signingKey)

                .require("role", "ETUDIANT")

                .build()

                .parseSignedClaims(token)

                .getPayload();

        // 3. Verification de l'expiration

        if (claims.getExpiration() == null
                || !claims.getExpiration().after(new Date())) {

            throw new JwtException(
                    "Token expire ou expiration absente"
            );
        }

        // 4. Recuperation de l'identifiant etudiant

        Long etudiantId =
                Long.parseLong(claims.getSubject());

        if (etudiantId <= 0) {

            throw new JwtException(
                    "Identifiant etudiant invalide"
            );
        }

        return etudiantId;
    }

    // Validation des informations d'inscription

    private void validerInscription(
            InscriptionRequest request) {

        if (request == null) {

            throw AuthException.requeteInvalide(
                    "Le corps de la requête est obligatoire."
            );
        }

        if (request.getNom() == null
                || request.getNom().isBlank()
                || request.getNom().trim().length() > 100) {

            throw AuthException.requeteInvalide(
                    "Le nom est obligatoire (100 caractères maximum)."
            );
        }

        if (request.getPrenom() == null
                || request.getPrenom().isBlank()
                || request.getPrenom().trim().length() > 100) {

            throw AuthException.requeteInvalide(
                    "Le prénom est obligatoire (100 caractères maximum)."
            );
        }

        if (request.getEmail() == null
                || request.getEmail().isBlank()) {

            throw AuthException.requeteInvalide(
                    "L'email est obligatoire."
            );
        }

        String email =
                normaliserEmail(request.getEmail());

        if (email.length() > 180
                || !EMAIL.matcher(email).matches()) {

            throw AuthException.requeteInvalide(
                    "L'email n'est pas valide."
            );
        }

        String motDePasse = request.getMotDePasse();

        if (motDePasse == null
                || motDePasse.length() < 8
                || motDePasse.length() > 128) {

            throw AuthException.requeteInvalide(
                    "Le mot de passe doit contenir entre 8 et 128 caractères."
            );
        }
    }

    // Normalisation de l'email

    private static String normaliserEmail(
            String email) {

        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    // Hachage PBKDF2

    private static byte[] pbkdf2(
            char[] password,
            byte[] salt,
            int iterations) {

        PBEKeySpec spec = new PBEKeySpec(
                password,
                salt,
                iterations,
                HASH_BITS
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            return factory.generateSecret(spec)
                    .getEncoded();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Hachage du mot de passe impossible.",
                    e
            );

        } finally {

            spec.clearPassword();
        }
    }
}
