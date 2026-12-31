import React, { useEffect, useState } from "react";
import { adminApi } from "./adminApi.js";

const VIDE = { titre: "", entreprise: "", ville: "", emailContact: "", urlUnique: "", description: "" };
const CHAMPS = [
    ["titre", "Titre *"], ["entreprise", "Entreprise *"], ["ville", "Ville"],
    ["emailContact", "Email de contact"], ["urlUnique", "URL de l'annonce"]
];

function Tableau({ titres, children }) {
    return (
        <div className="table-container">
            <table className="historique-table">
                <thead><tr>{titres.map((t) => <th key={t}>{t}</th>)}</tr></thead>
                <tbody>{children}</tbody>
            </table>
        </div>
    );
}

function AdminCataloguePage({ token }) {
    const [onglet, setOnglet] = useState("offres");
    const [offres, setOffres] = useState([]);
    const [etudiants, setEtudiants] = useState([]);
    const [filtre, setFiltre] = useState("");
    const [form, setForm] = useState(VIDE);
    const [message, setMessage] = useState("");
    const [erreur, setErreur] = useState("");

    const charger = () =>
        Promise.all([adminApi(token, "/offres"), adminApi(token, "/etudiants")])
            .then(([o, e]) => { setOffres(o); setEtudiants(e); })
            .catch((e) => setErreur(e.message));

    useEffect(() => { charger(); }, [token]);

    async function ajouter(event) {
        event.preventDefault();
        setErreur("");
        setMessage("");
        try {
            await adminApi(token, "/offres", "POST", form);
            setForm(VIDE);
            setMessage("Offre ajoutée.");
            charger();
        } catch (e) {
            setErreur(e.message);
        }
    }

    async function supprimer(offre, force = false) {
        if (!force && !window.confirm(`Supprimer « ${offre.titre} » ?`)) return;
        setErreur("");
        setMessage("");
        try {
            await adminApi(token, `/offres/${offre.id}${force ? "?force=true" : ""}`, "DELETE");
            setMessage("Offre supprimée.");
            charger();
        } catch (e) {
            if (e.status === 409 && window.confirm(`${e.message} Continuer ?`)) {
                supprimer(offre, true);
            } else {
                setErreur(e.message);
            }
        }
    }

    const q = filtre.trim().toLowerCase();
    const visibles = offres.filter((o) =>
        [o.titre, o.entreprise, o.ville, o.source].join(" ").toLowerCase().includes(q));

    return (
        <>
            <h2>Catalogue</h2>
            <div className="auth-tabs">
                {[["offres", `Offres (${offres.length})`], ["etudiants", `Étudiants (${etudiants.length})`]].map(([id, nom]) => (
                    <button key={id} className={onglet === id ? "btn-primary" : "btn-secondary"}
                            onClick={() => setOnglet(id)}>
                        {nom}
                    </button>
                ))}
            </div>
            {message && <p className="message-success">{message}</p>}
            {erreur && <p className="message-erreur">{erreur}</p>}

            {onglet === "offres" ? (
                <>
                    <form className="offre-card" onSubmit={ajouter}>
                        <h3>Ajouter une offre</h3>
                        <div className="profil-grid">
                            {CHAMPS.map(([cle, libelle]) => (
                                <div key={cle} className="email-container">
                                    <label htmlFor={cle}>{libelle}</label>
                                    <input id={cle} value={form[cle]} required={libelle.endsWith("*")}
                                           onChange={(e) => setForm({ ...form, [cle]: e.target.value })} />
                                </div>
                            ))}
                        </div>
                        <div className="email-container">
                            <label htmlFor="description">Description</label>
                            <textarea id="description" className="profil-textarea" rows={4} value={form.description}
                                      onChange={(e) => setForm({ ...form, description: e.target.value })} />
                        </div>
                        <div className="actions-lettre"><button className="btn-primary">Ajouter</button></div>
                    </form>
                    <div className="email-container">
                        <label htmlFor="filtre">Filtrer (titre, entreprise, ville, source)</label>
                        <input id="filtre" value={filtre} onChange={(e) => setFiltre(e.target.value)} />
                    </div>
                    <br />
                    <Tableau titres={["Titre", "Entreprise", "Ville", "Source", ""]}>
                        {visibles.map((o) => (
                            <tr key={o.id}>
                                <td>{o.titre}</td><td>{o.entreprise}</td><td>{o.ville}</td><td>{o.source}</td>
                                <td><button className="btn-secondary" onClick={() => supprimer(o)}>Supprimer</button></td>
                            </tr>
                        ))}
                    </Tableau>
                </>
            ) : (
                <Tableau titres={["Nom", "Email", "Filière", "Niveau", "Compétences"]}>
                    {etudiants.map((e) => (
                        <tr key={e.id}>
                            <td>{e.prenom} {e.nom}</td><td>{e.email}</td><td>{e.filiere || "—"}</td>
                            <td>{e.niveau || "—"}</td><td>{e.competences || "—"}</td>
                        </tr>
                    ))}
                </Tableau>
            )}
        </>
    );
}

export default AdminCataloguePage;
