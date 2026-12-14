
import React from "react";

function HistoriquePage({ candidatures = null }) {

    return (

        <div className="historique-page">

            <h2>Historique des candidatures</h2>

            <p className="historique-description">
                Retrouvez et suivez vos candidatures
                aux offres de stage.
            </p>

            {candidatures === null ? (

                <div className="offre-card">

                    <h3>Historique indisponible</h3>

                    <p>
                        La connexion au service des
                        candidatures reste à configurer.
                    </p>

                </div>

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
                                        {candidature.dateCandidature}
                                    </td>

                                    <td>
                                        <span className="statut-badge">
                                            {candidature.statut}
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
