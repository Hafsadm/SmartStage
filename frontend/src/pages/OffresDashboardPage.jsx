import React, { useEffect, useState } from "react";
import { fetchOffres, refreshOffres } from "../utils/matchingApi.js";
import { formatCriterionWeight, getScoreBadge } from "../utils/matchingHelpers.js";

const FILTERS_DEFAUT = {
    minScore: 0,
    tri: "score_desc",
    statut: "ALL",
    ville: "",
    q: ""
};

function OffresDashboardPage({ token, onGoToProfil, onSelectOffre }) {
    const [filters, setFilters] = useState(FILTERS_DEFAUT);
    const [dashboard, setDashboard] = useState(null);
    const [chargement, setChargement] = useState(true);
    const [rafraichissement, setRafraichissement] = useState(false);
    const [erreur, setErreur] = useState("");
    const [infoRefresh, setInfoRefresh] = useState("");
    const [detailsOuverts, setDetailsOuverts] = useState({});

    async function chargerOffres(activeFilters = filters) {
        setChargement(true);
        setErreur("");
        try {
            const data = await fetchOffres(token, activeFilters);
            setDashboard(data);
        } catch (err) {
            setErreur(err.message);
        } finally {
            setChargement(false);
        }
    }

    useEffect(() => {
        chargerOffres(filters);
    }, [token, filters.minScore, filters.tri, filters.statut]);

    function handleFilterSubmit(event) {
        event.preventDefault();
        chargerOffres(filters);
    }

    function reinitialiserFiltres() {
        setFilters(FILTERS_DEFAUT);
        chargerOffres(FILTERS_DEFAUT);
    }

    async function handleRefresh() {
        setRafraichissement(true);
        setErreur("");
        setInfoRefresh("");
        try {
            const res = await refreshOffres(token);
            setInfoRefresh(
                `${res.message || "Actualisation terminée"} (${res.totalEnBase} offres au total, ${res.ignoreesDoublons} doublon(s) ignoré(s), mode ${res.mode}).`
            );
            await chargerOffres(filters);
        } catch (err) {
            setErreur(err.message);
        } finally {
            setRafraichissement(false);
        }
    }

    function toggleDetails(offreId) {
        setDetailsOuverts((prev) => ({
            ...prev,
            [offreId]: !prev[offreId]
        }));
    }

    const offres = dashboard?.offres || [];

    return (
        <div className="dashboard-page">
            <div className="dashboard-header">
                <div>
                    <h2>Offres de stage classées par compatibilité</h2>
                    <p className="dashboard-subtitle">
                        {dashboard?.profilPresent ? (
                            <>
                                Profil actif :{" "}
                                <strong>{dashboard.filiereEtudiant || "Filière non précisée"}</strong>
                                {dashboard.niveauEtudes ? ` · ${dashboard.niveauEtudes}` : ""}
                                {" · "}
                                {(dashboard.competencesEtudiant || []).length} compétence(s)
                            </>
                        ) : (
                            "Aucun profil CV détecté : déposez votre CV pour obtenir un classement personnalisé."
                        )}
                    </p>
                </div>

                <div className="dashboard-actions">
                    <button
                        type="button"
                        className="btn-secondary"
                        onClick={handleRefresh}
                        disabled={rafraichissement}
                    >
                        {rafraichissement ? "Actualisation..." : "Actualiser les offres"}
                    </button>
                    {onGoToProfil && (
                        <button
                            type="button"
                            className="btn-primary"
                            onClick={onGoToProfil}
                        >
                            {dashboard?.profilPresent ? "Modifier mon profil" : "Déposer mon CV"}
                        </button>
                    )}
                </div>
            </div>

            {!chargement && dashboard && !dashboard.profilPresent && (
                <div className="banner-warning">
                    <div>
                        <strong>Votre profil n'est pas encore renseigné.</strong>
                        <p>
                            Importez votre CV PDF ou saisissez votre filière et vos compétences pour
                            calculer votre score multicritère sur chaque offre.
                        </p>
                    </div>
                    {onGoToProfil && (
                        <button type="button" className="btn-primary" onClick={onGoToProfil}>
                            Compléter mon profil
                        </button>
                    )}
                </div>
            )}

            {infoRefresh && <p className="message-success">{infoRefresh}</p>}
            {erreur && <p className="message-erreur">{erreur}</p>}

            <form className="filters-bar" onSubmit={handleFilterSubmit}>
                <div className="filter-group">
                    <label htmlFor="filter-q">Mot-clé</label>
                    <input
                        id="filter-q"
                        type="text"
                        value={filters.q}
                        onChange={(e) => setFilters({ ...filters, q: e.target.value })}
                        placeholder="Java, React, Data, entreprise..."
                    />
                </div>

                <div className="filter-group">
                    <label htmlFor="filter-ville">Ville</label>
                    <input
                        id="filter-ville"
                        type="text"
                        value={filters.ville}
                        onChange={(e) => setFilters({ ...filters, ville: e.target.value })}
                        placeholder="Casablanca, Rabat..."
                    />
                </div>

                <div className="filter-group">
                    <label htmlFor="filter-min-score">Score minimum</label>
                    <select
                        id="filter-min-score"
                        value={filters.minScore}
                        onChange={(e) =>
                            setFilters({ ...filters, minScore: Number(e.target.value) })
                        }
                    >
                        <option value={0}>Tous les scores</option>
                        <option value={40}>40% et plus</option>
                        <option value={60}>60% et plus</option>
                        <option value={75}>75% et plus</option>
                    </select>
                </div>

                <div className="filter-group">
                    <label htmlFor="filter-statut">Statut</label>
                    <select
                        id="filter-statut"
                        value={filters.statut}
                        onChange={(e) => setFilters({ ...filters, statut: e.target.value })}
                    >
                        <option value="ALL">Toutes</option>
                        <option value="NON_POSTULE">Non postulées</option>
                        <option value="POSTULE">Déjà postulées</option>
                    </select>
                </div>

                <div className="filter-group">
                    <label htmlFor="filter-tri">Trier par</label>
                    <select
                        id="filter-tri"
                        value={filters.tri}
                        onChange={(e) => setFilters({ ...filters, tri: e.target.value })}
                    >
                        <option value="score_desc">Meilleur score</option>
                        <option value="score_asc">Score croissant</option>
                        <option value="competences_desc">Score compétences</option>
                        <option value="date_desc">Plus récentes</option>
                    </select>
                </div>

                <div className="filter-buttons">
                    <button type="submit" className="btn-primary">
                        Filtrer
                    </button>
                    <button
                        type="button"
                        className="btn-secondary"
                        onClick={reinitialiserFiltres}
                    >
                        Réinitialiser
                    </button>
                </div>
            </form>

            <p className="results-count">
                {chargement
                    ? "Calcul du matching en cours..."
                    : `${offres.length} offre(s) affichée(s)`}
            </p>

            {!chargement && offres.length === 0 ? (
                <div className="offre-card">
                    <h3>Aucune offre ne correspond aux filtres sélectionnés</h3>
                    <p>Essayez d'abaisser le score minimum ou de réinitialiser les filtres.</p>
                </div>
            ) : (
                <div className="offres-list">
                    {offres.map((offre) => {
                        const badge = getScoreBadge(offre.scoreGlobal, offre.plafonne);
                        const isOpen = !!detailsOuverts[offre.id];
                        const postule = offre.statut === "POSTULE";

                        return (
                            <article key={offre.id} className="offre-match-card">
                                <div className="offre-match-top">
                                    <div className="offre-match-title-block">
                                        <div className="offre-meta-tags">
                                            {offre.ville && (
                                                <span className="meta-pill">{offre.ville}</span>
                                            )}
                                            {offre.source && (
                                                <span className="meta-pill meta-source">
                                                    {offre.source}
                                                </span>
                                            )}
                                            {postule && (
                                                <span className="statut-badge">Postulé</span>
                                            )}
                                        </div>
                                        <h3>{offre.titre}</h3>
                                        <p className="offre-entreprise">{offre.entreprise}</p>
                                    </div>

                                    <div className="score-badge-box">
                                        <span className={`score-badge ${badge.tone}`}>
                                            {badge.label}
                                        </span>
                                        <span className="score-caption">{badge.description}</span>
                                        {offre.plafonne && (
                                            <span className="plafond-tag">
                                                Offre peu détaillée · Plafond 60%
                                            </span>
                                        )}
                                    </div>
                                </div>

                                {offre.avertissement && (
                                    <div className="offre-avertissement">
                                        {offre.avertissement}
                                    </div>
                                )}

                                {offre.description && (
                                    <p className="offre-description">{offre.description}</p>
                                )}

                                <div className="skills-comparison">
                                    {offre.competencesPresentes?.length > 0 && (
                                        <div className="skills-group">
                                            <span className="skills-label">
                                                Compétences maîtrisées :
                                            </span>
                                            <div className="chips-row">
                                                {offre.competencesPresentes.map((skill) => (
                                                    <span
                                                        key={skill}
                                                        className="chip chip-present"
                                                    >
                                                        {skill}
                                                    </span>
                                                ))}
                                            </div>
                                        </div>
                                    )}

                                    {offre.competencesManquantes?.length > 0 && (
                                        <div className="skills-group">
                                            <span className="skills-label">
                                                Compétences manquantes (par importance) :
                                            </span>
                                            <div className="chips-row">
                                                {offre.competencesManquantes.map((m) => (
                                                    <span
                                                        key={m.nom}
                                                        className={`chip ${
                                                            m.requise
                                                                ? "chip-missing-req"
                                                                : "chip-missing-opt"
                                                        }`}
                                                        title={`${m.categorie} · Importance ${m.poids}/5`}
                                                    >
                                                        {m.nom} ·{" "}
                                                        {m.requise ? "Requise" : "Bonus"} (
                                                        {m.poids}/5)
                                                    </span>
                                                ))}
                                            </div>
                                        </div>
                                    )}
                                </div>

                                <div className="offre-match-footer">
                                    <div className="footer-links">
                                        <button
                                            type="button"
                                            className="btn-secondary"
                                            onClick={() => toggleDetails(offre.id)}
                                        >
                                            {isOpen
                                                ? "Masquer le détail du score"
                                                : "Explication du score"}
                                        </button>
                                        {offre.urlUnique &&
                                            !offre.urlUnique.startsWith("https://smartstage.local/") && (
                                                <a
                                                    href={offre.urlUnique}
                                                    target="_blank"
                                                    rel="noreferrer"
                                                    className="offre-ext-link"
                                                >
                                                    Voir l'annonce source
                                                </a>
                                            )}
                                        {offre.emailContact && (
                                            <span className="contact-hint">
                                                Contact : {offre.emailContact}
                                            </span>
                                        )}
                                    </div>

                                    {onSelectOffre && (
                                        <button
                                            type="button"
                                            className="btn-success"
                                            onClick={() => onSelectOffre(offre)}
                                        >
                                            {postule
                                                ? "Revoir / Candidature envoyée"
                                                : "Préparer ma candidature"}
                                        </button>
                                    )}
                                </div>

                                {isOpen && offre.detailsCriteres?.length > 0 && (
                                    <div className="criteria-breakdown">
                                        <h4>Détail du calcul par critère</h4>
                                        {offre.detailsCriteres.map((critere) => (
                                            <div key={critere.code} className="critere-row">
                                                <div className="critere-head">
                                                    <span className="critere-name">
                                                        {critere.libelle}
                                                    </span>
                                                    <span className="critere-weight">
                                                        {formatCriterionWeight(
                                                            critere.poidsBase,
                                                            critere.poidsEffectif,
                                                            critere.actif
                                                        )}
                                                    </span>
                                                    <span className="critere-score">
                                                        {critere.actif && critere.score !== null
                                                            ? `${critere.score}%`
                                                            : "N/A"}
                                                    </span>
                                                </div>
                                                {critere.actif && critere.score !== null && (
                                                    <div className="progress-track">
                                                        <div
                                                            className="progress-fill"
                                                            style={{
                                                                width: `${Math.min(
                                                                    100,
                                                                    Math.max(0, critere.score)
                                                                )}%`
                                                            }}
                                                        />
                                                    </div>
                                                )}
                                                <p className="critere-explication">
                                                    {critere.explication}
                                                </p>
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </article>
                        );
                    })}
                </div>
            )}
        </div>
    );
}

export default OffresDashboardPage;
