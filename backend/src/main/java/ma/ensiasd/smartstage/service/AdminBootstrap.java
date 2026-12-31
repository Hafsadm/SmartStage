package ma.ensiasd.smartstage.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.repository.EtudiantRepository;

/** Crée le compte administrateur au démarrage. */
@Singleton
@Startup
public class AdminBootstrap {

    static final String EMAIL = "ensiasd@admin.com";

    @Inject
    private EtudiantRepository repository;

    @Inject
    private AuthService authService;

    @PostConstruct
    void creerAdmin() {
        Etudiant admin = repository.findByEmail(EMAIL).orElseGet(Etudiant::new);
        if ("ADMIN".equals(admin.getRole()) && admin.getId() != null) {
            return;
        }
        String motDePasse = System.getenv("ADMIN_PASSWORD");
        if (motDePasse == null || motDePasse.isBlank()) {
            motDePasse = "ENSIASD2026";
        }
        admin.setNom("ENSIASD");
        admin.setPrenom("Admin");
        admin.setEmail(EMAIL);
        // Si quelqu'un avait déjà inscrit cet email, son mot de passe est remplacé.
        admin.setMotDePasseHash(authService.hashMotDePasse(motDePasse));
        admin.setRole("ADMIN");
        repository.save(admin);
    }
}
