export function getScoreBadge(score, plafonne = false) {
    if (score === null || score === undefined || Number.isNaN(Number(score))) {
        return {
            label: "Non évalué",
            tone: "score-none",
            description: "Complétez votre profil pour calculer le score."
        };
    }

    const numeric = Number(score);
    let tone = "score-low";
    let description = "Compatibilité faible";

    if (numeric >= 75) {
        tone = "score-high";
        description = "Forte compatibilité";
    } else if (numeric >= 50) {
        tone = "score-mid";
        description = "Compatibilité moyenne";
    }

    return {
        label: `${numeric.toFixed(1).replace(/\.0$/, "")}%`,
        tone,
        description: plafonne ? `${description} (plafonné ≤ 60%)` : description
    };
}

export function buildOffresQueryString(filters = {}) {
    const params = new URLSearchParams();

    if (filters.minScore !== undefined && filters.minScore !== "" && Number(filters.minScore) > 0) {
        params.set("minScore", String(filters.minScore));
    }
    if (filters.tri) {
        params.set("tri", filters.tri);
    }
    if (filters.statut && filters.statut !== "ALL") {
        params.set("statut", filters.statut);
    }
    if (filters.ville && filters.ville.trim()) {
        params.set("ville", filters.ville.trim());
    }
    if (filters.q && filters.q.trim()) {
        params.set("q", filters.q.trim());
    }

    const qs = params.toString();
    return qs ? `?${qs}` : "";
}

export function formatCriterionWeight(poidsBase, poidsEffectif, actif) {
    if (!actif) {
        return "Critère absent (poids redistribué)";
    }
    if (Math.abs(poidsEffectif - poidsBase) < 0.2) {
        return `Poids ${poidsEffectif}%`;
    }
    return `Poids ${poidsEffectif}% (base ${poidsBase}%)`;
}
