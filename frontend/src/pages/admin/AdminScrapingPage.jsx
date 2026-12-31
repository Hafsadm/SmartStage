import React, { useEffect, useState } from "react";
import { adminApi } from "./adminApi.js";

const ETAPES = ["1. Collecte Jsoup", "2. Parsing", "3. Dédoublonnage urlUnique", "4. Base de données / Fallback JSON"];

function AdminScrapingPage({ token }) {
    const [etat, setEtat] = useState(null);
    const [enCours, setEnCours] = useState(false);
    const [message, setMessage] = useState("");
    const [erreur, setErreur] = useState("");

    const charger = () =>
        adminApi(token, "/scraping/status").then(setEtat).catch((e) => setErreur(e.message));

    useEffect(() => { charger(); }, [token]);

    async function lancer() {
        setEnCours(true);
        setErreur("");
        setMessage("");
        try {
            const resultat = await adminApi(token, "/scraping/run", "POST");
            setMessage(`${resultat.message} (mode ${resultat.mode})`);
        } catch (e) {
            setErreur(e.message);
        } finally {
            await charger();
            setEnCours(false);
        }
    }

    return (
        <>
            <div className="dashboard-header">
                <h2>Scraping{etat ? ` — ${etat.totalOffres} offres en base` : ""}</h2>
                <button className="btn-primary" onClick={lancer} disabled={enCours}>
                    {enCours ? "Scraping en cours..." : "Lancer le scraping"}
                </button>
            </div>
            <div className="etapes">
                {ETAPES.map((etape, i) => (
                    <React.Fragment key={etape}>
                        {i > 0 && <span>→</span>}
                        <div className="etape">{etape}</div>
                    </React.Fragment>
                ))}
            </div>
            {message && <p className="message-success">{message}</p>}
            {erreur && <p className="message-erreur">{erreur}</p>}
            <div className="table-container">
                <table className="historique-table">
                    <thead>
                        <tr>
                            {["Date", "Déclencheur", "Durée", "Collectées", "Ajoutées", "Doublons", "Fallback", "Statut"]
                                .map((t) => <th key={t}>{t}</th>)}
                        </tr>
                    </thead>
                    <tbody>
                        {etat?.logs.map((l) => (
                            <tr key={l.id} title={l.message}>
                                <td>{new Date(l.dateExecution).toLocaleString("fr-FR")}</td>
                                <td>{l.declencheur}</td>
                                <td>{(l.dureeMs / 1000).toFixed(1)} s</td>
                                <td>{l.collectees}</td>
                                <td>{l.ajoutees}</td>
                                <td>{l.doublons}</td>
                                <td>{l.fallbackUtilise ? "Oui" : "Non"}</td>
                                <td>{l.statut}</td>
                            </tr>
                        ))}
                        {etat?.logs.length === 0 && <tr><td colSpan="8">Aucun cycle enregistré.</td></tr>}
                    </tbody>
                </table>
            </div>
        </>
    );
}

export default AdminScrapingPage;
