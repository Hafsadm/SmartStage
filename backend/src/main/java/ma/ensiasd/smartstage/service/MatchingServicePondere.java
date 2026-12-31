package ma.ensiasd.smartstage.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Specializes;
import jakarta.inject.Inject;
import ma.ensiasd.smartstage.dto.CritereScoreDto;
import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.entity.Compatibilite;
import ma.ensiasd.smartstage.entity.MatchingConfig;
import ma.ensiasd.smartstage.entity.OffreStage;
import ma.ensiasd.smartstage.entity.ProfilVirtuel;
import ma.ensiasd.smartstage.repository.MatchingConfigRepository;

/**
 * Remplace MatchingService dans CDI (sans le modifier) pour appliquer les poids de l'administrateur.
 * Sans configuration (ou avec 60/20/20), le score d'origine est conservé à l'identique.
 */
@Specializes
@ApplicationScoped
public class MatchingServicePondere extends MatchingService {

    @Inject
    private MatchingConfigRepository configRepository;

    @Override
    public OffreMatchingDto evaluerOffre(ProfilVirtuel profil, OffreStage offre, Compatibilite existing) {
        OffreMatchingDto dto = super.evaluerOffre(profil, offre, existing);
        configRepository.lire().ifPresent(c -> appliquer(dto, c));
        return dto;
    }

    static void appliquer(OffreMatchingDto dto, MatchingConfig c) {
        if (dto.getScoreGlobal() == null || (c.getAlpha() == 60 && c.getBeta() == 20 && c.getGamma() == 20)) {
            return;
        }
        Double comp = dto.getScoreCompetences();
        Double texte = dto.getScoreTexte();
        Double filiere = dto.getScoreFiliere();
        double total = (comp != null ? c.getAlpha() : 0) + (texte != null ? c.getBeta() : 0)
                + (filiere != null ? c.getGamma() : 0);
        double brut = total == 0 ? 0 : arrondi(((comp != null ? comp * c.getAlpha() : 0)
                + (texte != null ? texte * c.getBeta() : 0)
                + (filiere != null ? filiere * c.getGamma() : 0)) / total);
        dto.setScoreAvantPlafond(brut);
        dto.setScoreGlobal(dto.isPlafonne() ? Math.min(brut, 60.0) : brut);
        if (dto.isPlafonne()) {
            dto.setAvertissement("Offre peu détaillée : score plafonné à 60% (score brut " + brut + "%).");
        }

        // Dans alpha, requises et optionnelles gardent leur ratio 45/15.
        boolean req = dto.getScoreCompetencesRequises() != null;
        boolean opt = dto.getScoreCompetencesOptionnelles() != null;
        double partReq = req ? (opt ? 0.75 : 1) : 0;
        for (CritereScoreDto d : dto.getDetailsCriteres()) {
            double base = switch (d.getCode()) {
                case "COMPETENCES_REQUISES" -> c.getAlpha() * 0.75;
                case "COMPETENCES_OPTIONNELLES" -> c.getAlpha() * 0.25;
                case "TEXTE_CV" -> c.getBeta();
                default -> c.getGamma();
            };
            double effectif = switch (d.getCode()) {
                case "COMPETENCES_REQUISES" -> c.getAlpha() * partReq;
                case "COMPETENCES_OPTIONNELLES" -> opt ? c.getAlpha() * (1 - partReq) : 0;
                default -> base;
            };
            d.setPoidsBase(arrondi(base));
            d.setPoidsEffectif(d.isActif() && total > 0 ? arrondi(effectif * 100 / total) : 0);
        }
    }

    private static double arrondi(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
