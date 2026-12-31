import React, { useEffect, useState } from "react";
import { adminApi } from "./adminApi.js";

function Barre({ libelle, valeur, max, classe = "" }) {
    return (
        <div className="barre">
            <span>{libelle}</span>
            <div className="progress-track">
                <div className={`progress-fill ${classe}`} style={{ width: `${max ? (100 * valeur) / max : 0}%` }} />
            </div>
            <span>{valeur}</span>
        </div>
    );
}

function Repartition({ titre, donnees }) {
    const lignes = Object.entries(donnees).sort((a, b) => b[1] - a[1]).slice(0, 10);
    return (
        <div className="offre-card">
            <h3>{titre}</h3>
            {lignes.map(([nom, n]) => <Barre key={nom} libelle={nom} valeur={n} max={lignes[0][1]} />)}
        </div>
    );
}

function AdminStatsPage({ token }) {
    const [stats, setStats] = useState(null);
    const [erreur, setErreur] = useState("");

    useEffect(() => {
        adminApi(token, "/stats").then(setStats).catch((e) => setErreur(e.message));
    }, [token]);

    if (erreur) return <p className="message-erreur">{erreur}</p>;
    if (!stats) return <p>Chargement...</p>;

    const max = Math.max(1, ...stats.competences.flatMap((c) => [c.marche, c.etudiants]));
    const kpis = [
        ["Étudiants", stats.etudiants],
        ["Offres actives", stats.offres],
        ["Paires de compatibilité", stats.compatibilites],
        ["Score moyen", stats.scoreMoyen == null ? "—" : `${stats.scoreMoyen}%`]
    ];

    return (
        <>
            <div className="dashboard-header">
                <h2>Statistiques</h2>
                <span className={`chip ${stats.gemini === "active" ? "chip-present" : "chip-missing-opt"}`}>
                    API Gemini : {stats.gemini === "active" ? "clé configurée" : "mode fallback"}
                </span>
            </div>
            <div className="profil-grid">
                {kpis.map(([nom, valeur]) => (
                    <div key={nom} className="offre-card kpi">{nom}<strong>{valeur}</strong></div>
                ))}
            </div>
            <div className="offre-card admin-bloc">
                <h3>Top 10 compétences : marché (bleu) / étudiants (bleu clair)</h3>
                {stats.competences.map((c) => (
                    <div key={c.nom}>
                        <Barre libelle={c.nom} valeur={c.marche} max={max} />
                        <Barre libelle="" valeur={c.etudiants} max={max} classe="etudiants" />
                    </div>
                ))}
            </div>
            <div className="profil-grid admin-bloc">
                <Repartition titre="Offres par source" donnees={stats.sources} />
                <Repartition titre="Offres par ville" donnees={stats.villes} />
            </div>
        </>
    );
}

export default AdminStatsPage;
