package ma.ensiasd.smartstage.service;

import ma.ensiasd.smartstage.dto.OffreMatchingDto;
import ma.ensiasd.smartstage.entity.MatchingConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MatchingServicePondereTest {

    private static OffreMatchingDto dto() {
        OffreMatchingDto d = new OffreMatchingDto();
        d.setScoreGlobal(42.0);
        d.setScoreCompetences(100.0);
        d.setScoreTexte(50.0);
        d.setScoreFiliere(0.0);
        return d;
    }

    @Test
    void lesPoidsParDefautNeChangentRien() {
        OffreMatchingDto d = dto();
        MatchingServicePondere.appliquer(d, new MatchingConfig(60, 20, 20));
        assertEquals(42.0, d.getScoreGlobal());
    }

    @Test
    void appliqueLesPoidsEtRedistribueLesCriteresAbsents() {
        OffreMatchingDto d = dto();
        MatchingServicePondere.appliquer(d, new MatchingConfig(50, 30, 20));
        assertEquals(65.0, d.getScoreGlobal());

        d.setScoreTexte(null);
        MatchingServicePondere.appliquer(d, new MatchingConfig(50, 30, 20));
        assertEquals(71.4, d.getScoreGlobal());
    }

    @Test
    void conserveLePlafond() {
        OffreMatchingDto d = dto();
        d.setPlafonne(true);
        MatchingServicePondere.appliquer(d, new MatchingConfig(100, 0, 0));
        assertEquals(60.0, d.getScoreGlobal());
    }
}
