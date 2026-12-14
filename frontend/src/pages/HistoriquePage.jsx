
import React, { useState, useEffect } from "react";

import {
    chargerHistorique
} from "../utils/candidatureApi.js";

function HistoriquePage({ token }) {

    const [candidatures, setCandidatures] = useState([]);
    const [chargement, setChargement] = useState(true);
    const [erreur, setErreur] = useState("");

    useEffect(() => {

        let actif = true;

        async function charger() {

            setChargement(true);
            setErreur("");
            setCandidatures([]);

            try {

                const data = await chargerHistorique(token);

                if (!Array.isArray(data)) {

                    throw new Error(
                        "Reponse du serveur invalide"
                    );
                }

                if (actif) {
                    setCandidatures(data);
                }

            } catch (error) {

                if (actif) {
                    setErreur(error.message);
                }

            } finally {

                if (actif) {
                    setChargement(false);
                }
            }
        }

        charger();

        return () => {
            actif = false;
        };

    }, [token]);

    return (

        <div className="historique-page">

            <h2>Historique des candidatures</h2>

            <p className="historique-description">

                Retrouvez et suivez vos candidatures
                aux offres de stage.

            </p>

            {!token ? (

                <p className="message-erreur">

                    Veuillez vous connecter.

                </p>

            ) : chargement ? (

                <p>Chargement des candidatures...</p>

            ) : erreur ? (

                <p className="message-erreur">

                    {erreur}

                </p>

            ) : candidatures.length === 0 ? (

                <div className="offre-card">

                    <h3>Aucune candidature</h3>

                    <p>

                        Vous n'avez pas encore postulé
                        à une offre de stage.

                    </p>

                </div>

            ) : (

                <div className="table-container">

                    <table className="historique-table">

                        <thead>

                            <tr>

                                <th>Offre de stage</th>

                                <th>Entreprise</th>

                                <th>Date de candidature</th>

                                <th>Statut</th>

                            </tr>

                        </thead>

                        <tbody>

                            {candidatures.map((candidature) => (

                                <tr key={candidature.id}>

                                    <td>
                                        {candidature.intitule}
                                    </td>

                                    <td>
                                        {candidature.entreprise}
                                    </td>

                                    <td>
                                        {new Date(
                                            candidature.dateCandidature
                                        ).toLocaleString("fr-FR")}
                                    </td>

                                    <td>

                                        <span className="statut-badge">

                                            {candidature.statut === "POSTULE"
                                                ? "Postulé"
                                                : candidature.statut}

                                        </span>

                                    </td>

                                </tr>

                            ))}

                        </tbody>

                    </table>

                </div>

            )}

        </div>
    );
}

export default HistoriquePage;
