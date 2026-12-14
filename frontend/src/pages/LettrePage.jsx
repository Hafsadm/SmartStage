
import React, { useState } from "react";

import {
    preparerEmail,
    ouvrirGmail,
    copierLettre,
    ouvrirMailto
} from "../utils/candidatureEmail.js";

function LettrePage() {

    const [lettre, setLettre] = useState("");
    const [chargement, setChargement] = useState(false);
    const [erreur, setErreur] = useState("");
    const [lettreGeneree, setLettreGeneree] = useState(false);
    const [message, setMessage] = useState("");
    const [email, setEmail] = useState("");

    const intitule = "Développeur Backend Java";

    // 1. Generation de la lettre avec Gemini

    async function genererLettre() {

        if (chargement || lettreGeneree) {
            return;
        }

        setChargement(true);
        setErreur("");

        try {

            const response = await fetch(
                "http://localhost:8080/api/lettre/test",
                {
                    method: "POST"
                }
            );

            if (!response.ok) {
                throw new Error("Erreur de generation");
            }

            const data = await response.json();

            if (!data.lettre || !data.lettre.trim()) {
                throw new Error("Lettre vide");
            }

            setLettre(data.lettre);
            setLettreGeneree(true);

        } catch (error) {

            setErreur(
                "Impossible de générer la lettre. Veuillez réessayer."
            );

        } finally {

            setChargement(false);
        }
    }

    // 2. Verification de la candidature

    function candidatureValide() {

        setErreur("");
        setMessage("");

        if (!lettre.trim()) {

            setErreur("Veuillez générer une lettre.");

            return false;
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {

            setErreur("Veuillez saisir une adresse email valide.");

            return false;
        }

        return true;
    }

    // 3. Copier la lettre

    async function copier() {

        setErreur("");
        setMessage("");

        const contenu = preparerEmail(
            email,
            intitule,
            lettre
        );

        const succes = await copierLettre(contenu.corps);

        if (succes) {

            setMessage("Lettre copiée dans le presse-papiers.");

        } else {

            setErreur("Veuillez copier la lettre manuellement.");
        }
    }

    // 4. Postuler avec Gmail

    async function postuler() {

        if (!candidatureValide()) {
            return;
        }

        const contenu = preparerEmail(
            email.trim(),
            intitule,
            lettre
        );

        if (contenu.lettreLongue) {

            const copie = copierLettre(contenu.corps);

            ouvrirGmail(contenu.gmailUrl);

            const succes = await copie;

            setMessage(
                succes
                    ? "Lettre copiée. Collez-la dans Gmail avec Ctrl + V."
                    : "Copiez manuellement votre lettre et collez-la dans Gmail."
            );

        } else {

            ouvrirGmail(contenu.gmailUrl);

            setMessage(
                "Vérifiez votre message dans Gmail avant de l'envoyer."
            );
        }
    }

    // 5. Solution de secours mailto

    async function utiliserMailto() {

        if (!candidatureValide()) {
            return;
        }

        const contenu = preparerEmail(
            email.trim(),
            intitule,
            lettre
        );

        if (contenu.lettreLongue) {

            const succes = await copierLettre(contenu.corps);

            setMessage(
                succes
                    ? "Lettre copiée. Collez-la dans votre messagerie."
                    : "Copiez et collez manuellement votre lettre."
            );
        }

        ouvrirMailto(contenu.mailtoUrl);
    }

    return (

        <div className="lettre-page">

            <h2>Lettre de motivation</h2>

            <div className="offre-card">

                <p>Offre de démonstration</p>

                <h3>{intitule}</h3>

                <p>Entreprise Demo</p>

                <p>Java, SQL, Git et Docker</p>

            </div>

            <button
                className="btn-primary"
                onClick={genererLettre}
                disabled={chargement || lettreGeneree}
            >
                {chargement
                    ? "Génération en cours..."
                    : lettreGeneree
                        ? "Lettre générée"
                        : "Générer ma lettre"}
            </button>

            {erreur && (
                <p className="message-erreur">
                    {erreur}
                </p>
            )}

            {lettreGeneree && (

                <div className="lettre-container">

                    <h3>Votre lettre de motivation</h3>

                    <textarea
                        value={lettre}
                        onChange={(e) =>
                            setLettre(e.target.value)
                        }
                        rows={20}
                    />

                    <div className="email-container">

                        <label htmlFor="email">
                            Adresse email du recruteur
                        </label>

                        <input
                            id="email"
                            type="email"
                            value={email}
                            placeholder="recruteur@example.com"
                            onChange={(e) =>
                                setEmail(e.target.value)
                            }
                        />

                    </div>

                    <div className="actions-lettre">

                        <button
                            className="btn-secondary"
                            onClick={copier}
                            disabled={!lettre.trim()}
                        >
                            Copier la lettre
                        </button>

                        <button
                            className="btn-success"
                            onClick={postuler}
                            disabled={!lettre.trim()}
                        >
                            Postuler avec Gmail
                        </button>

                        <button
                            className="btn-secondary"
                            onClick={utiliserMailto}
                            disabled={!lettre.trim()}
                        >
                            Autre messagerie
                        </button>

                    </div>

                </div>
            )}

            {message && (
                <p className="message-success">
                    {message}
                </p>
            )}

        </div>
    );
}

export default LettrePage;
