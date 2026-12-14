
import React, { useEffect, useState } from "react";

import {
    preparerEmail,
    ouvrirGmail,
    copierLettre,
    ouvrirMailto
} from "../utils/candidatureEmail.js";

import {
    genererLettre,
    confirmerCandidature
} from "../utils/candidatureApi.js";

function LettrePage({ token, selectedOffreId, onBackToOffres }) {

    const [offreId, setOffreId] = useState(
        selectedOffreId ? String(selectedOffreId) : ""
    );
    const [offre, setOffre] = useState(null);
    const [lettre, setLettre] = useState("");
    const [email, setEmail] = useState("");

    const [chargement, setChargement] = useState(false);
    const [confirmation, setConfirmation] = useState(false);
    const [candidatureEnregistree, setCandidatureEnregistree] =
        useState(false);

    const [lettrePreparee, setLettrePreparee] = useState(null);
    const [erreur, setErreur] = useState("");
    const [message, setMessage] = useState("");

    // 1. Generation personnalisee de la lettre

    async function genererPourId(rawId) {

        setErreur("");
        setMessage("");

        const id = Number(rawId);

        if (!Number.isSafeInteger(id) || id <= 0) {
            setErreur("Veuillez saisir un identifiant valide.");
            return;
        }

        setChargement(true);

        try {

            const data = await genererLettre(id, token);

            if (!data?.lettre || !data.lettre.trim()) {

                throw new Error("Lettre vide");
            }

            setOffre(data);

            setLettre(data.lettre);

            setEmail(data.emailContact || "");

            setLettrePreparee(null);

            setCandidatureEnregistree(false);

        } catch (error) {

            setErreur(error.message);

        } finally {

            setChargement(false);
        }
    }

    async function generer() {
        await genererPourId(offreId);
    }

    useEffect(() => {
        if (selectedOffreId) {
            const idStr = String(selectedOffreId);
            setOffreId(idStr);
            setOffre(null);
            setLettre("");
            setLettrePreparee(null);
            setCandidatureEnregistree(false);
            genererPourId(idStr);
        }
    }, [selectedOffreId, token]);

    // 2. Verification des informations

    function candidatureValide() {

        setErreur("");
        setMessage("");

        if (!offre || !lettre.trim()) {

            setErreur("Veuillez generer une lettre.");

            return false;
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {

            setErreur("Adresse email invalide.");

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
            offre.intitule,
            lettre
        );

        const succes = await copierLettre(contenu.corps);

        if (succes) {

            setMessage("Lettre copiee dans le presse-papiers.");

        } else {

            setErreur("Veuillez copier la lettre manuellement.");
        }
    }

    // 4. Ouverture de Gmail

    async function postuler() {

        if (!candidatureValide()) {
            return;
        }

        const contenu = preparerEmail(
            email.trim(),
            offre.intitule,
            lettre
        );

        setLettrePreparee({
            offreId: offre.offreId,
            lettre
        });

        if (contenu.lettreLongue) {

            const copie = copierLettre(contenu.corps);

            ouvrirGmail(contenu.gmailUrl);

            const succes = await copie;

            setMessage(
                succes
                    ? "Lettre copiee. Collez-la dans Gmail avec Ctrl + V."
                    : "Copiez manuellement votre lettre dans Gmail."
            );

        } else {

            ouvrirGmail(contenu.gmailUrl);

            setMessage(
                "Verifiez votre message dans Gmail avant de l'envoyer."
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
            offre.intitule,
            lettre
        );

        setLettrePreparee({
            offreId: offre.offreId,
            lettre
        });

        if (contenu.lettreLongue) {

            const succes = await copierLettre(contenu.corps);

            setMessage(
                succes
                    ? "Collez la lettre dans votre messagerie."
                    : "Copiez manuellement votre lettre."
            );
        }

        ouvrirMailto(contenu.mailtoUrl);
    }

    // 6. Enregistrement de la candidature dans PostgreSQL

    async function enregistrer() {

        if (!lettrePreparee
                || confirmation
                || candidatureEnregistree) {

            return;
        }

        setConfirmation(true);
        setErreur("");
        setMessage("");

        try {

            const resultat = await confirmerCandidature(
                lettrePreparee.offreId,
                lettrePreparee.lettre,
                token
            );

            if (!resultat?.datePostulation) {
                throw new Error("Confirmation invalide");
            }

            setCandidatureEnregistree(true);

            setMessage(
                "Candidature enregistree dans votre historique."
            );

        } catch (error) {

            setErreur(error.message);

        } finally {

            setConfirmation(false);
        }
    }

    // 7. Preparation d'une nouvelle candidature

    function reinitialiser() {

        setOffreId("");
        setOffre(null);
        setLettre("");
        setEmail("");
        setLettrePreparee(null);
        setCandidatureEnregistree(false);
        setErreur("");
        setMessage("");
    }

    return (

        <div className="lettre-page">

            <div className="dashboard-header">
                <h2>Lettre de motivation</h2>
                {onBackToOffres && (
                    <button
                        type="button"
                        className="btn-secondary"
                        onClick={onBackToOffres}
                    >
                        Retour aux offres
                    </button>
                )}
            </div>

            <div className="offre-card">

                <div className="email-container">

                    <label htmlFor="offreId">
                        Identifiant de l'offre
                    </label>

                    <input
                        id="offreId"
                        type="number"
                        min="1"
                        step="1"
                        value={offreId}
                        disabled={chargement || !!offre}
                        onChange={(e) =>
                            setOffreId(e.target.value)
                        }
                        placeholder="Exemple : 1"
                    />

                </div>

                {offre && (

                    <>

                        <h3>{offre.intitule}</h3>

                        <p>{offre.entreprise}</p>

                    </>

                )}

            </div>

            <p>
                La generation par IA peut transmettre votre nom,
                votre filiere et vos competences a Gemini.
            </p>

            <button
                className="btn-primary"
                onClick={generer}
                disabled={chargement || !!offre}
            >

                {chargement
                    ? "Generation en cours..."
                    : offre
                        ? "Lettre generee"
                        : "Generer ma lettre"}

            </button>

            {offre && (

                <div className="lettre-container">

                    <h3>Votre lettre de motivation</h3>

                    <textarea
                        rows={20}
                        value={lettre}
                        disabled={
                            !!lettrePreparee ||
                            candidatureEnregistree
                        }
                        onChange={(e) =>
                            setLettre(e.target.value)
                        }
                    />

                    <div className="email-container">

                        <label htmlFor="email">
                            Email du recruteur
                        </label>

                        <input
                            id="email"
                            type="email"
                            value={email}
                            disabled={
                                !!lettrePreparee ||
                                candidatureEnregistree
                            }
                            onChange={(e) =>
                                setEmail(e.target.value)
                            }
                            placeholder="recruteur@example.com"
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
                            disabled={
                                !lettre.trim() ||
                                confirmation ||
                                candidatureEnregistree
                            }
                        >
                            Postuler avec Gmail
                        </button>

                        <button
                            className="btn-secondary"
                            onClick={utiliserMailto}
                            disabled={
                                !lettre.trim() ||
                                confirmation ||
                                candidatureEnregistree
                            }
                        >
                            Autre messagerie
                        </button>

                    </div>

                    {lettrePreparee
                        && !candidatureEnregistree && (

                        <div className="offre-card">

                            <p>
                                Confirmez uniquement si vous avez
                                reellement envoye votre candidature.
                            </p>

                            <button
                                className="btn-success"
                                onClick={enregistrer}
                                disabled={confirmation}
                            >

                                {confirmation
                                    ? "Enregistrement..."
                                    : "Je confirme avoir envoye la candidature"}

                            </button>

                            <button
                                className="btn-secondary"
                                disabled={confirmation}
                                onClick={() => {
                                    setLettrePreparee(null);
                                    setMessage("");
                                }}
                            >
                                Modifier la lettre
                            </button>

                        </div>

                    )}

                    <button
                        className="btn-secondary"
                        onClick={reinitialiser}
                        disabled={confirmation}
                    >
                        Nouvelle candidature
                    </button>

                </div>

            )}

            {erreur && (

                <p className="message-erreur">

                    {erreur}

                </p>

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
