package ma.ensiasd.smartstage.resource;

import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OffreResourceTest {

    @Test
    void filtreParScoreStatutVilleMotCleEtTri() {
        OffreMatchingDto o1 = dto(1L, "Stage Java", "TechCorp", "Casablanca", 85.0, 90.0, "NON_POSTULE", 1);
        OffreMatchingDto o2 = dto(2L, "Stage React", "WebStudio", "Rabat", 55.0, 60.0, "POSTULE", 0);
        OffreMatchingDto o3 = dto(3L, "Stage Python IA", "DataLab", "Casablanca", 72.0, 80.0, "NON_POSTULE", 2);

        List<OffreMatchingDto> all = List.of(o1, o2, o3);

        List<OffreMatchingDto> high = OffreResource.filtrerEtTrier(all, 70.0, null, "score_desc", null, null, null, null);
        assertEquals(List.of(1L, 3L), high.stream().map(OffreMatchingDto::getId).toList());

        List<OffreMatchingDto> asc = OffreResource.filtrerEtTrier(all, null, null, "score_asc", null, null, null, null);
        assertEquals(List.of(2L, 3L, 1L), asc.stream().map(OffreMatchingDto::getId).toList());

        List<OffreMatchingDto> postule = OffreResource.filtrerEtTrier(all, null, null, "score_desc", "POSTULE", null, null, null);
        assertEquals(1, postule.size());
        assertEquals(2L, postule.get(0).getId());

        List<OffreMatchingDto> casa = OffreResource.filtrerEtTrier(all, null, null, "date_desc", null, "casa", null, "python");
        assertEquals(1, casa.size());
        assertEquals(3L, casa.get(0).getId());
    }

    private static OffreMatchingDto dto(
            Long id, String titre, String entreprise, String ville,
            double scoreGlobal, double scoreComp, String statut, int hoursAgo) {
        OffreMatchingDto d = new OffreMatchingDto();
        d.setId(id);
        d.setTitre(titre);
        d.setEntreprise(entreprise);
        d.setVille(ville);
        d.setDescription("Description " + titre);
        d.setScoreGlobal(scoreGlobal);
        d.setScoreCompetences(scoreComp);
        d.setStatut(statut);
        d.setDatePublication(LocalDateTime.of(2026, 12, 14, 12, 0).minusHours(hoursAgo));
        return d;
    }
}
