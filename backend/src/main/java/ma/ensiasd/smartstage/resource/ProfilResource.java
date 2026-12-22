package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.EntityPart;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import ma.ensiasd.smartstage.config.JwtRequired;
import ma.ensiasd.smartstage.dto.ProfilDto;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import ma.ensiasd.smartstage.service.CvService;
import ma.ensiasd.smartstage.service.SkillsDictionary;

import java.io.IOException;
import java.io.InputStream;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Gestion du profil virtuel étudiant et dépôt du CV PDF. */
@RequestScoped
@JwtRequired
@Path("/profil")
@Produces(MediaType.APPLICATION_JSON)
public class ProfilResource {

    private static final Logger LOGGER = Logger.getLogger(ProfilResource.class.getName());

    @Inject
    private EtudiantRepository etudiantRepository;

    @Inject
    private ProfilVirtuelRepository profilVirtuelRepository;

    @Inject
    private CvService cvService;

    @Inject
    private SkillsDictionary skillsDictionary;

    @Context
    private SecurityContext securityContext;

    @GET
    public Response obtenirProfil() {
        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }
        Etudiant etudiant = etudiantRepository.findById(etudiantId).orElse(null);
        if (etudiant == null) {
            return unauthorizedResponse();
        }
        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId).orElse(null);
        return Response.ok(toDto(etudiant, profil)).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    public Response mettreAJourProfil(ProfilUpdateRequest request) {
        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }
        Etudiant etudiant = etudiantRepository.findById(etudiantId).orElse(null);
        if (etudiant == null) {
            return unauthorizedResponse();
        }
        if (request == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("erreur", "Corps de requête manquant"))
                    .build();
        }

        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId)
                .orElseGet(() -> {
                    ProfilVirtuel p = new ProfilVirtuel();
                    p.setEtudiant(etudiant);
                    return p;
                });

        if (request.emailExtrait != null) {
            String trimmed = request.emailExtrait.trim().toLowerCase();
            profil.setEmailExtrait(trimmed.isEmpty() ? etudiant.getEmail() : trimmed);
        } else if (profil.getEmailExtrait() == null) {
            profil.setEmailExtrait(etudiant.getEmail());
        }

        if (request.niveauEtudes != null) {
            profil.setNiveauEtudes(truncate(request.niveauEtudes.trim(), 80));
        }
        if (request.filiere != null) {
            profil.setFiliere(truncate(request.filiere.trim(), 150));
        }
        if (request.competences != null) {
            Set<String> normalized = skillsDictionary.parseStoredSkills(request.competences);
            profil.setCompetences(String.join(", ", normalized));
        }
        if (request.texteBrutCv != null && !request.texteBrutCv.isBlank()) {
            profil.setTexteBrutCv(request.texteBrutCv.trim());
        }

        ProfilVirtuel saved = profilVirtuelRepository.save(profil);
        return Response.ok(toDto(etudiant, saved)).build();
    }

    @POST
    @Path("/cv")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response deposerCv(List<EntityPart> parts) {
        // Lecture du corps multipart par JAX-RS : @FormParam passait par le getParts() d'Undertow,
        // refusé sans <multipart-config> (UT010057), d'où un 400 vide avant d'entrer ici.
        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }
        Etudiant etudiant = etudiantRepository.findById(etudiantId).orElse(null);
        if (etudiant == null) {
            return unauthorizedResponse();
        }
        EntityPart filePart = parts == null ? null : parts.stream()
                .filter(part -> "file".equals(part.getName()))
                .findFirst()
                .orElse(null);
        if (filePart == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("erreur", "Aucun fichier CV fourni (champ 'file' attendu)."))
                    .build();
        }

        try (InputStream is = filePart.getContent()) {
            byte[] bytes = is.readNBytes(CvService.MAX_FILE_SIZE_BYTES + 1);
            if (bytes.length > CvService.MAX_FILE_SIZE_BYTES) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("erreur", "Le fichier PDF dépasse la limite de 5 Mo."))
                        .build();
            }
            String fileName = filePart.getFileName().orElse("cv.pdf");
            ProfilVirtuel saved = cvService.analyserEtSauvegarderCv(etudiantId, bytes, fileName);
            return Response.ok(toDto(etudiant, saved)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("erreur", e.getMessage()))
                    .build();
        } catch (IOException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("erreur", "Impossible de lire le fichier envoyé."))
                    .build();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Échec de l'analyse du CV", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("erreur", "Erreur interne pendant l'analyse du CV. Réessayez."))
                    .build();
        }
    }

    private ProfilDto toDto(Etudiant etudiant, ProfilVirtuel profil) {
        ProfilDto dto = new ProfilDto();
        dto.setEtudiantId(etudiant.getId());
        dto.setNom(etudiant.getNom());
        dto.setPrenom(etudiant.getPrenom());
        dto.setEmailCompte(etudiant.getEmail());
        if (profil != null) {
            dto.setProfilPresent(true);
            dto.setEmailExtrait(profil.getEmailExtrait());
            dto.setNiveauEtudes(profil.getNiveauEtudes());
            dto.setFiliere(profil.getFiliere());
            dto.setCompetences(profil.getCompetences());
            dto.setCompetencesListe(new ArrayList<>(
                    skillsDictionary.parseStoredSkills(profil.getCompetences())));
            dto.setTexteBrutCv(profil.getTexteBrutCv());
            dto.setDateMiseAJour(profil.getDateMiseAJour());
        } else {
            dto.setProfilPresent(false);
            dto.setEmailExtrait(etudiant.getEmail());
        }
        return dto;
    }

    private Long resolveEtudiantId() {
        if (securityContext == null) {
            return null;
        }
        Principal principal = securityContext.getUserPrincipal();
        if (principal == null || principal.getName() == null) {
            return null;
        }
        try {
            long id = Long.parseLong(principal.getName());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Response unauthorizedResponse() {
        return Response.status(Response.Status.UNAUTHORIZED)
                .header("WWW-Authenticate", "Bearer")
                .entity(Map.of("erreur", "Authentification obligatoire"))
                .build();
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return null;
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    public static class ProfilUpdateRequest {
        public String emailExtrait;
        public String niveauEtudes;
        public String filiere;
        public String competences;
        public String texteBrutCv;
    }
}
