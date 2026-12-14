package ma.ensiasd.smartstage.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import ma.ensiasd.smartstage.config.JwtRequired;
import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.dto.OffresDashboardResponse;
import ma.ensiasd.smartstage.dto.RefreshResult;
import ma.ensiasd.smartstage.entity.Compatibilite;
import ma.ensiasd.smartstage.entity.Etudiant;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.CompatibiliteRepository;
import ma.ensiasd.smartstage.repository.EtudiantRepository;
import ma.ensiasd.smartstage.repository.OffreStageRepository;
import ma.ensiasd.smartstage.repository.ProfilVirtuelRepository;
import ma.ensiasd.smartstage.service.MatchingService;
import ma.ensiasd.smartstage.service.ScraperService;
import ma.ensiasd.smartstage.service.SkillsDictionary;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Endpoints REST pour la consultation des offres classées et le rafraîchissement du scraping. */
@RequestScoped
@JwtRequired
@Path("/offres")
@Produces(MediaType.APPLICATION_JSON)
public class OffreResource {

    @Inject
    private OffreStageRepository offreStageRepository;

    @Inject
    private ProfilVirtuelRepository profilVirtuelRepository;

    @Inject
    private EtudiantRepository etudiantRepository;

    @Inject
    private CompatibiliteRepository compatibiliteRepository;

    @Inject
    private MatchingService matchingService;

    @Inject
    private ScraperService scraperService;

    @Inject
    private SkillsDictionary skillsDictionary;

    @Context
    private SecurityContext securityContext;

    @GET
    public Response listerOffres(
            @QueryParam("minScore") Double minScore,
            @QueryParam("maxScore") Double maxScore,
            @QueryParam("tri") @DefaultValue("score_desc") String tri,
            @QueryParam("statut") String statut,
            @QueryParam("ville") String ville,
            @QueryParam("source") String source,
            @QueryParam("q") String recherche) {

        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }

        Etudiant etudiant = etudiantRepository.findById(etudiantId).orElse(null);
        if (etudiant == null) {
            return unauthorizedResponse();
        }

        List<OffreStage> offres = offreStageRepository.findAllOrderByDateDesc();
        if (offres.isEmpty()) {
            scraperService.chargerOffresSecours();
            offres = offreStageRepository.findAllOrderByDateDesc();
        }

        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId).orElse(null);
        List<OffreMatchingDto> evaluated = matchingService.evaluerEtSauvegarderTout(etudiant, profil, offres);

        List<OffreMatchingDto> filtered = filtrerEtTrier(
                evaluated, minScore, maxScore, tri, statut, ville, source, recherche);

        OffresDashboardResponse response = new OffresDashboardResponse();
        response.setProfilPresent(profil != null);
        if (profil != null) {
            response.setFiliereEtudiant(profil.getFiliere());
            response.setNiveauEtudes(profil.getNiveauEtudes());
            response.setCompetencesEtudiant(new ArrayList<>(
                    skillsDictionary.parseStoredSkills(profil.getCompetences())));
        }
        response.setTotal(filtered.size());
        response.setOffres(filtered);

        return Response.ok(response).build();
    }

    @GET
    @Path("/{offreId}")
    public Response detailOffre(@PathParam("offreId") Long offreId) {
        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }
        if (offreId == null || offreId <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("erreur", "Identifiant offre invalide"))
                    .build();
        }

        Optional<OffreStage> found = offreStageRepository.findById(offreId);
        if (found.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("erreur", "Offre introuvable"))
                    .build();
        }

        ProfilVirtuel profil = profilVirtuelRepository.findByEtudiantId(etudiantId).orElse(null);
        Compatibilite existing = compatibiliteRepository.findByEtudiantAndOffre(etudiantId, offreId).orElse(null);
        OffreMatchingDto dto = matchingService.evaluerOffre(profil, found.get(), existing);
        return Response.ok(dto).build();
    }

    @POST
    @Path("/refresh")
    public Response rafraichirOffres() {
        Long etudiantId = resolveEtudiantId();
        if (etudiantId == null) {
            return unauthorizedResponse();
        }
        RefreshResult result = scraperService.rafraichirOffres();
        return Response.ok(result).build();
    }

    @GET
    @Path("/skills")
    public Response listerCompetences() {
        List<Map<String, Object>> skills = skillsDictionary.getAllSkills().stream()
                .map(def -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("nom", def.getNom());
                    item.put("categorie", def.getCategorie());
                    item.put("poids", def.getPoids());
                    item.put("synonymes", def.getSynonymes());
                    return item;
                })
                .toList();
        return Response.ok(skills).build();
    }

    static List<OffreMatchingDto> filtrerEtTrier(
            List<OffreMatchingDto> items,
            Double minScore,
            Double maxScore,
            String tri,
            String statut,
            String ville,
            String source,
            String recherche) {

        String normStatut = statut != null && !statut.isBlank() ? statut.trim().toUpperCase(Locale.ROOT) : null;
        String normVille = ville != null && !ville.isBlank() ? ville.trim().toLowerCase(Locale.ROOT) : null;
        String normSource = source != null && !source.isBlank() ? source.trim().toLowerCase(Locale.ROOT) : null;
        String normQuery = recherche != null && !recherche.isBlank() ? recherche.trim().toLowerCase(Locale.ROOT) : null;

        List<OffreMatchingDto> filtered = new ArrayList<>();
        for (OffreMatchingDto dto : items) {
            if (minScore != null && (dto.getScoreGlobal() == null || dto.getScoreGlobal() < minScore)) {
                continue;
            }
            if (maxScore != null && (dto.getScoreGlobal() == null || dto.getScoreGlobal() > maxScore)) {
                continue;
            }
            if (normStatut != null && !"ALL".equals(normStatut)) {
                String currentStatut = dto.getStatut() != null ? dto.getStatut().toUpperCase(Locale.ROOT) : "NON_POSTULE";
                if (!normStatut.equals(currentStatut)) {
                    continue;
                }
            }
            if (normVille != null) {
                String currentVille = dto.getVille() != null ? dto.getVille().toLowerCase(Locale.ROOT) : "";
                if (!currentVille.contains(normVille)) {
                    continue;
                }
            }
            if (normSource != null && !"all".equals(normSource)) {
                String currentSource = dto.getSource() != null ? dto.getSource().toLowerCase(Locale.ROOT) : "";
                if (!currentSource.contains(normSource)) {
                    continue;
                }
            }
            if (normQuery != null && !matchesQuery(dto, normQuery)) {
                continue;
            }
            filtered.add(dto);
        }

        filtered.sort(buildComparator(tri));
        return filtered;
    }

    private static boolean matchesQuery(OffreMatchingDto dto, String q) {
        return containsIgnoreCase(dto.getTitre(), q)
                || containsIgnoreCase(dto.getEntreprise(), q)
                || containsIgnoreCase(dto.getVille(), q)
                || containsIgnoreCase(dto.getDescription(), q);
    }

    private static boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private static Comparator<OffreMatchingDto> buildComparator(String tri) {
        String mode = tri != null ? tri.trim().toLowerCase(Locale.ROOT) : "score_desc";
        Comparator<OffreMatchingDto> byDateDesc = Comparator.comparing(
                OffreMatchingDto::getDatePublication,
                Comparator.nullsLast(Comparator.reverseOrder()));

        return switch (mode) {
            case "score_asc" -> Comparator.comparing(
                    OffreMatchingDto::getScoreGlobal,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(byDateDesc);
            case "date_desc" -> byDateDesc.thenComparing(
                    OffreMatchingDto::getScoreGlobal,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "competences_desc" -> Comparator.comparing(
                    OffreMatchingDto::getScoreCompetences,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(byDateDesc);
            default -> Comparator.comparing(
                    OffreMatchingDto::getScoreGlobal,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(byDateDesc);
        };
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
}
