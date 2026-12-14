import React, { useState } from "react";
import { loginEtudiant, registerEtudiant } from "../utils/matchingApi.js";

function ConnexionPage({ onConnexion }) {
    const [mode, setMode] = useState("login");
    const [nom, setNom] = useState("");
    const [prenom, setPrenom] = useState("");
    const [email, setEmail] = useState("");
    const [motDePasse, setMotDePasse] = useState("");
    const [chargement, setChargement] = useState(false);
    const [erreur, setErreur] = useState("");
    const [succes, setSucces] = useState("");

    async function soumettre(event) {
        event.preventDefault();
        if (chargement) {
            return;
        }
        setChargement(true);
        setErreur("");
        setSucces("");

        try {
            if (mode === "register") {
                await registerEtudiant({
                    nom: nom.trim(),
                    prenom: prenom.trim(),
                    email: email.trim(),
                    motDePasse
                });
                const session = await loginEtudiant({
                    email: email.trim(),
                    motDePasse
                });
                setMotDePasse("");
                onConnexion(session);
            } else {
                const session = await loginEtudiant({
                    email: email.trim(),
                    motDePasse
                });
                if (typeof session?.token !== "string" || !session.token.trim()) {
                    throw new Error("Token JWT introuvable");
                }
                setMotDePasse("");
                onConnexion(session);
            }
        } catch (err) {
            setErreur(err.message);
        } finally {
            setChargement(false);
        }
    }

    return (
        <div className="connexion-page">
            <div className="auth-tabs">
                <button
                    type="button"
                    className={mode === "login" ? "btn-primary" : "btn-secondary"}
                    onClick={() => {
                        setMode("login");
                        setErreur("");
                        setSucces("");
                    }}
                >
                    Connexion
                </button>
                <button
                    type="button"
                    className={mode === "register" ? "btn-primary" : "btn-secondary"}
                    onClick={() => {
                        setMode("register");
                        setErreur("");
                        setSucces("");
                    }}
                >
                    Inscription
                </button>
            </div>

            <h2>{mode === "login" ? "Connexion étudiant" : "Créer un compte étudiant"}</h2>

            <form className="offre-card" onSubmit={soumettre}>
                {mode === "register" && (
                    <div className="profil-grid">
                        <div className="email-container">
                            <label htmlFor="auth-prenom">Prénom</label>
                            <input
                                id="auth-prenom"
                                type="text"
                                value={prenom}
                                onChange={(e) => setPrenom(e.target.value)}
                                required
                            />
                        </div>
                        <div className="email-container">
                            <label htmlFor="auth-nom">Nom</label>
                            <input
                                id="auth-nom"
                                type="text"
                                value={nom}
                                onChange={(e) => setNom(e.target.value)}
                                required
                            />
                        </div>
                    </div>
                )}

                <div className="email-container">
                    <label htmlFor="auth-email">Adresse email</label>
                    <input
                        id="auth-email"
                        type="email"
                        value={email}
                        autoComplete="email"
                        onChange={(e) => setEmail(e.target.value)}
                        required
                    />
                </div>

                <div className="email-container">
                    <label htmlFor="auth-password">
                        Mot de passe {mode === "register" ? "(8 caractères minimum)" : ""}
                    </label>
                    <input
                        id="auth-password"
                        type="password"
                        value={motDePasse}
                        minLength={mode === "register" ? 8 : undefined}
                        autoComplete={mode === "login" ? "current-password" : "new-password"}
                        onChange={(e) => setMotDePasse(e.target.value)}
                        required
                    />
                </div>

                {erreur && <p className="message-erreur">{erreur}</p>}
                {succes && <p className="message-success">{succes}</p>}

                <div className="actions-lettre">
                    <button className="btn-primary" type="submit" disabled={chargement}>
                        {chargement
                            ? "Traitement..."
                            : mode === "login"
                                ? "Se connecter"
                                : "Créer mon compte"}
                    </button>
                </div>
            </form>
        </div>
    );
}

export default ConnexionPage;
