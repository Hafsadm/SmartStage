
import test from "node:test";
import assert from "node:assert/strict";

import { preparerEmail } from "./candidatureEmail.js";

// Test 1 : Lettre courte

test("Preparation d'une lettre courte", () => {

    const resultat = preparerEmail(
        "recruteur@example.com",
        "Stage Java",
        "Bonjour, je souhaite postuler."
    );

    assert.equal(resultat.lettreLongue, false);

    assert.ok(resultat.gmailUrl.includes("&body="));

    assert.ok(resultat.mailtoUrl.includes("&body="));
});

// Test 2 : Extraction de l'objet

test("Extraction de l'objet de la lettre", () => {

    const resultat = preparerEmail(
        "recruteur@example.com",
        "Stage Java",
        "Objet : Candidature Java\n\nMadame, Monsieur"
    );

    assert.equal(resultat.objet, "Candidature Java");

    assert.equal(resultat.corps, "Madame, Monsieur");
});

// Test 3 : Lettre longue

test("Gestion d'une lettre longue", () => {

    const resultat = preparerEmail(
        "recruteur@example.com",
        "Stage Java",
        "Bonjour ".repeat(500)
    );

    assert.equal(resultat.lettreLongue, true);

    assert.equal(resultat.gmailUrl.includes("&body="), false);

    assert.equal(resultat.mailtoUrl.includes("&body="), false);

    assert.ok(resultat.corps.length > 1800);
});

// Test 4 : Encodage des caracteres speciaux

test("Encodage des accents et caracteres speciaux", () => {

    const resultat = preparerEmail(
        "recruteur@example.com",
        "Développeur Java",
        "Étudiant motivé & disponible."
    );

    const url = new URL(resultat.gmailUrl);

    assert.equal(
        url.searchParams.get("to"),
        "recruteur@example.com"
    );

    assert.equal(
        url.searchParams.get("body"),
        "Étudiant motivé & disponible."
    );
});
