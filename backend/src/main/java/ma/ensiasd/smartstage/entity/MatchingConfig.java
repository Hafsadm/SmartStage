package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;

/** Poids du matching en % (ligne unique, id = 1). */
@Entity
@Table(name = "matching_config")
public class MatchingConfig {

    @Id
    private Long id = 1L;
    private int alpha;
    private int beta;
    private int gamma;

    public MatchingConfig() {
    }

    public MatchingConfig(int alpha, int beta, int gamma) {
        this.alpha = alpha;
        this.beta = beta;
        this.gamma = gamma;
    }

    public int getAlpha() { return alpha; }
    public int getBeta() { return beta; }
    public int getGamma() { return gamma; }
}
