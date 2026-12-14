import React, { useEffect, useState } from "react";
import {
    fetchProfil,
    fetchSkillsCatalog,
    updateProfil,
    uploadCvPdf
} from "../utils/matchingApi.js";

function ProfilPage({ token, onGoToOffres }) {
    const [chargement, setChargement] = useState(true);
    const [envoiCv, setEnvoiCv] = useState(false);
    const [sauvegarde, setSauvegarde] = useState(false);
    const [dragActive, setDragActive] = useState(false);

    const [emailExtrait, setEmailExtrait] = useState("");
    const [niveauEtudes, setNiveauEtudes] = useState("");
    const [filiere, setFiliere] = useState("");
    const [competences, setCompetences] = useState("");
    const [texteBrutCv, setTexteBrutCv] = useState("");
    const [catalog, setCatalog] = useState([]);

    const [erreur, setErreur] = useState("");
    const [message, setMessage] = useState("");

    useEffect(() => {
        let actif = true;
        async function charger() {
            setChargement(true);
            setErreur("");
            try {
                const [profil, skills] = await Promise.all([
                    fetchProfil(token),
                    fetchSkillsCatalog(token).catch(() => [])
                ]);
                if (!actif) {
                    return;
                }
                setEmailExtrait(profil.emailExtrait || "");
                setNiveauEtudes(profil.niveauEtudes || "");
                setFiliere(profil.filiere || "");
                setCompetences(profil.competences || "");
                setTexteBrutCv(profil.texteBrutCv || "");
                if (Array.isArray(skills)) {
                    setCatalog(skills);
                }
            } catch (err) {
                if (actif) {
                    setErreur(err.message);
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

    async function traiterFichierPdf(file) {
        if (!file) {
            return;
        }
        setErreur("");
        setMessage("");

        if (!file.name.toLowerCase().endsWith(".pdf")) {
            setErreur("Seuls les fichiers PDF (.pdf) sont acceptés.");
            return;
        }
        if (file.size > 5 * 1024 * 1024) {
            setErreur("Le CV ne doit pas dépasser 5 Mo.");
            return;
        }

        setEnvoiCv(true);
        try {
            const profil = await uploadCvPdf(token, file);
            setEmailExtrait(profil.emailExtrait || "");
            setNiveauEtudes(profil.niveauEtudes || "");
            setFiliere(profil.filiere || "");
            setCompetences(profil.competences || "");
            setTexteBrutCv(profil.texteBrutCv || "");
            setMessage("CV analysé avec succès. Vérifiez ou ajustez les informations extraites.");
        } catch (err) {
            setErreur(err.message);
        } finally {
            setEnvoiCv(false);
        }
    }

    function handleDrop(event) {
        event.preventDefault();
        setDragActive(false);
        const file = event.dataTransfer?.files?.[0];
        traiterFichierPdf(file);
    }

    async function sauvegarder(event) {
        event.preventDefault();
        setSauvegarde(true);
        setErreur("");
        setMessage("");
        try {
            const profil = await updateProfil(token, {
                emailExtrait,
                niveauEtudes,
                filiere,
                competences,
                texteBrutCv
            });
            setCompetences(profil.competences || "");
            setMessage("Profil enregistré. Vos scores de compatibilité ont été mis à jour.");
        } catch (err) {
            setErreur(err.message);
        } finally {
            setSauvegarde(false);
        }
    }

    function ajouterCompetence(nom) {
        const current = competences
            .split(/[,;\n]+/)
            .map((s) => s.trim())
            .filter(Boolean);
        if (!current.some((c) => c.toLowerCase() === nom.toLowerCase())) {
            setCompetences([...current, nom].join(", "));
        }
    }

    if (chargement) {
        return <p>Chargement de votre profil...</p>;
    }

    return (
        <div className="profil-page">
            <h2>Mon profil virtuel &amp; CV</h2>

            <div
                className={`cv-dropzone ${dragActive ? "drag-active" : ""}`}
                onDragOver={(e) => {
                    e.preventDefault();
                    setDragActive(true);
                }}
                onDragLeave={() => setDragActive(false)}
                onDrop={handleDrop}
            >
                <p>
                    <strong>Déposez votre CV au format PDF</strong> (glisser-déposer ou sélection manuelle, max 5 Mo)
                </p>
                <input
                    id="cv-file-input"
                    type="file"
                    accept="application/pdf,.pdf"
                    disabled={envoiCv}
                    onChange={(e) => traiterFichierPdf(e.target.files?.[0])}
                />
                {envoiCv && <p>Extraction du texte et détection des compétences...</p>}
            </div>

            {erreur && <p className="message-erreur">{erreur}</p>}
            {message && <p className="message-success">{message}</p>}

            <form className="offre-card" onSubmit={sauvegarder}>
                <div className="profil-grid">
                    <div className="email-container">
                        <label htmlFor="profil-filiere">Filière / Spécialité</label>
                        <input
                            id="profil-filiere"
                            type="text"
                            value={filiere}
                            onChange={(e) => setFiliere(e.target.value)}
                            placeholder="Ex : Génie Logiciel, Data Science & IA..."
                        />
                    </div>

                    <div className="email-container">
                        <label htmlFor="profil-niveau">Niveau d'études</label>
                        <input
                            id="profil-niveau"
                            type="text"
                            value={niveauEtudes}
                            onChange={(e) => setNiveauEtudes(e.target.value)}
                            placeholder="Ex : Bac+5, Master, Bac+3..."
                        />
                    </div>
                </div>

                <div className="email-container">
                    <label htmlFor="profil-email">Email de contact extrait</label>
                    <input
                        id="profil-email"
                        type="email"
                        value={emailExtrait}
                        onChange={(e) => setEmailExtrait(e.target.value)}
                        placeholder="etudiant@ecole.ma"
                    />
                </div>

                <div className="email-container">
                    <label htmlFor="profil-competences">
                        Compétences techniques (séparées par des virgules)
                    </label>
                    <input
                        id="profil-competences"
                        type="text"
                        value={competences}
                        onChange={(e) => setCompetences(e.target.value)}
                        placeholder="Java, Spring Boot, React, SQL, Docker, Git..."
                    />
                </div>

                {catalog.length > 0 && (
                    <div className="skills-suggestions">
                        <span className="skills-label">Ajout rapide depuis le dictionnaire :</span>
                        <div className="chips-row">
                            {catalog.slice(0, 18).map((s) => (
                                <button
                                    key={s.nom}
                                    type="button"
                                    className="chip chip-suggestion"
                                    onClick={() => ajouterCompetence(s.nom)}
                                >
                                    + {s.nom}
                                </button>
                            ))}
                        </div>
                    </div>
                )}

                <div className="email-container">
                    <label htmlFor="profil-texte">Résumé / texte brut du CV (utilisé pour la similarité)</label>
                    <textarea
                        id="profil-texte"
                        rows={5}
                        className="profil-textarea"
                        value={texteBrutCv}
                        onChange={(e) => setTexteBrutCv(e.target.value)}
                        placeholder="Collez ou ajustez le contenu de votre CV..."
                    />
                </div>

                <div className="actions-lettre">
                    <button type="submit" className="btn-primary" disabled={sauvegarde}>
                        {sauvegarde ? "Enregistrement..." : "Enregistrer mon profil"}
                    </button>
                    {onGoToOffres && (
                        <button type="button" className="btn-success" onClick={onGoToOffres}>
                            Voir les offres classées
                        </button>
                    )}
                </div>
            </form>
        </div>
    );
}

export default ProfilPage;
