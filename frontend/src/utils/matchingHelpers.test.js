import test from "node:test";
import assert from "node:assert/strict";

import {
    getScoreBadge,
    buildOffresQueryString,
    formatCriterionWeight
} from "./matchingHelpers.js";

test("getScoreBadge classe correctement les scores et le plafonnement", () => {
    const high = getScoreBadge(84.5, false);
    assert.equal(high.tone, "score-high");
    assert.equal(high.label, "84.5%");

    const mid = getScoreBadge(60, true);
    assert.equal(mid.tone, "score-mid");
    assert.equal(mid.label, "60%");
    assert.match(mid.description, /plafonné/);

    const low = getScoreBadge(32, false);
    assert.equal(low.tone, "score-low");

    const none = getScoreBadge(null, false);
    assert.equal(none.tone, "score-none");
});

test("buildOffresQueryString construit uniquement les filtres actifs", () => {
    const qs = buildOffresQueryString({
        minScore: 60,
        tri: "score_desc",
        statut: "NON_POSTULE",
        ville: " Casablanca ",
        q: "java"
    });
    assert.equal(qs, "?minScore=60&tri=score_desc&statut=NON_POSTULE&ville=Casablanca&q=java");

    const empty = buildOffresQueryString({ minScore: 0, statut: "ALL", ville: "", q: "" });
    assert.equal(empty, "");
});

test("formatCriterionWeight indique la redistribution des poids", () => {
    assert.match(formatCriterionWeight(15, 0, false), /redistribué/);
    assert.equal(formatCriterionWeight(45, 52.9, true), "Poids 52.9% (base 45%)");
    assert.equal(formatCriterionWeight(20, 20, true), "Poids 20%");
});
