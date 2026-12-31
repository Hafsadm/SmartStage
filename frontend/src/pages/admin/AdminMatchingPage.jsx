import React, { useEffect, useState } from "react";
import { adminApi } from "./adminApi.js";

const CURSEURS = [
    ["alpha", "α — Compétences"],
    ["beta", "β — Similarité textuelle"],
    ["gamma", "γ — Filière"]
];

function AdminMatchingPage({ token }) {
    const [poids, setPoids] = useState({ alpha: 60, beta: 20, gamma: 20 });
    const [etudiants, setEtudiants] = useState([]);
    const [offres, setOffres] = useState([]);
    const [etudiantId, setEtudiantId] = useState("");
    const [offreId, setOffreId] = useState("");
    const [audit, setAudit] = useState(null);
    const [explication, setExplication] = useState(null);
    const [occupe, setOccupe] = useState(false);
    const [message, setMessage] = useState("");
    const [erreur, setErreur] = useState("");

    useEffect(() => {
        Promise.all([
            adminApi(token, "/matching/config"),
            adminApi(token, "/etudiants"),
            adminApi(token, "/offres")
        ]).then(([c, e, o]) => {
            setPoids(c);
            setEtudiants(e);
            setOffres(o);
        }).catch((e) => setErreur(e.message));
    }, [token]);

    const total = poids.alpha + poids.beta + poids.gamma;

    async function executer(action) {
        setOccupe(true);
        setErreur("");
        setMessage("");
        try {
            await action();
        } catch (e) {
            setErreur(e.message);
        } finally {
            setOccupe(false);
        }
    }

    const enregistrer = () => executer(async () => {
        await adminApi(token, "/matching/config", "PUT", poids);
        const r = await adminApi(token, "/matching/recalculate", "POST");
        setAudit(null);
        setExplication(null);
        setMessage(`Poids enregistrés, ${r.paires} scores recalculés pour ${r.etudiants} étudiant(s).`);
    });

    const auditer = () => executer(async () => {
        setAudit(null);
        setExplication(null);
        setAudit(await adminApi(token, `/matching/audit?etudiantId=${etudiantId}&offreId=${offreId}`));
    });

    const expliquer = () => executer(async () => {
        setExplication(await adminApi(token, "/matching/explain", "POST", {
            etudiantId: Number(etudiantId),
            offreId: Number(offreId)
        }));
    });

    function choisir(setter, valeur) {
        setter(valeur);
        setAudit(null);
        setExplication(null);
    }

    const r = audit?.resultat;

    return (
        <>
            <h2>Matching</h2>
            {message && <p className="message-success">{message}</p>}
            {erreur && <p className="message-erreur">{erreur}</p>}

            <div className="offre-card">
                {CURSEURS.map(([cle, libelle]) => (
                    <label key={cle} className="curseur">
                        {libelle} : {poids[cle]} %
                        <input type="range" min="0" max="100" step="5" value={poids[cle]}
                               onChange={(e) => setPoids({ ...poids, [cle]: Number(e.target.value) })} />
                    </label>
                ))}
                <p>Total : <strong>{total} %</strong>{total !== 100 && " — le total doit être égal à 100 %"}</p>
                <button className="btn-primary" onClick={enregistrer} disabled={occupe || total !== 100}>
                    Enregistrer &amp; Recalculer
                </button>
            </div>

            <h2>Audit d'une paire CV ↔ Offre</h2>
            <div className="filters-bar">
                <div className="filter-group">
                    <label htmlFor="audit-etudiant">Étudiant</label>
                    <select id="audit-etudiant" value={etudiantId}
                            onChange={(e) => choisir(setEtudiantId, e.target.value)}>
                        <option value="">Choisir...</option>
                        {etudiants.map((e) => <option key={e.id} value={e.id}>{e.prenom} {e.nom}</option>)}
                    </select>
                </div>
                <div className="filter-group">
                    <label htmlFor="audit-offre">Offre</label>
                    <select id="audit-offre" value={offreId} onChange={(e) => choisir(setOffreId, e.target.value)}>
                        <option value="">Choisir...</option>
                        {offres.map((o) => <option key={o.id} value={o.id}>{o.titre} — {o.entreprise}</option>)}
                    </select>
                </div>
                <div className="filter-buttons">
                    <button className="btn-primary" onClick={auditer} disabled={occupe || !etudiantId || !offreId}>
                        Auditer
                    </button>
                </div>
            </div>

            {r && (
                <div className="offre-card">
                    <h3>Score global : {r.scoreGlobal} %</h3>
                    <p>{audit.formule}</p>
                    {r.detailsCriteres.map((d) => (
                        <p key={d.code}>
                            <strong>{d.libelle}</strong> : {d.actif ? `${d.score} % (poids ${d.poidsEffectif} %)` : "absent"}
                        </p>
                    ))}
                    <div className="chips-row">
                        {r.competencesPresentes.map((c) => <span key={c} className="chip chip-present">✓ {c}</span>)}
                        {r.competencesManquantes.map((c) => (
                            <span key={c.nom} className="chip chip-missing-opt">✗ {c.nom}</span>
                        ))}
                    </div>
                    <div className="actions-lettre">
                        <button className="btn-secondary" onClick={expliquer} disabled={occupe}>
                            Expliquer ce score avec Gemini
                        </button>
                    </div>
                    {explication && (
                        <>
                            <p style={{ whiteSpace: "pre-wrap", marginTop: 16 }}>{explication.explication}</p>
                            {explication.source === "fallback" && <small>Texte généré sans IA (fallback).</small>}
                        </>
                    )}
                </div>
            )}
        </>
    );
}

export default AdminMatchingPage;
