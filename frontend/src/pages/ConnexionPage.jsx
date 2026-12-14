
import React, { useState } from "react";

function ConnexionPage({ onConnexion }) {

    const [email, setEmail] = useState("");
    const [motDePasse, setMotDePasse] = useState("");
    const [chargement, setChargement] = useState(false);
    const [erreur, setErreur] = useState("");

    async function connecter(event) {

        event.preventDefault();

        if (chargement) {
            return;
        }

        setChargement(true);
        setErreur("");

        try {

            const response = await fetch(
                "/api/auth/login",
                {

                    method: "POST",

                    headers: {
                        "Content-Type": "application/json"
                    },

                    body: JSON.stringify({

                        email: email.trim(),

                        motDePasse

                    })
                }
            );

            const data = await response.json()
                .catch(() => null);

            if (!response.ok) {

                throw new Error(
                    data?.erreur ||
                    data?.message ||
                    "Connexion impossible"
                );
            }

            if (typeof data?.token !== "string"
                    || !data.token.trim()) {

                throw new Error(
                    "Token JWT introuvable"
                );
            }

            setMotDePasse("");

            onConnexion(data);

        } catch (error) {

            setErreur(error.message);

        } finally {

            setChargement(false);
        }
    }

    return (

        <div className="connexion-page">

            <h2>Connexion étudiant</h2>

            <form
                className="offre-card"
                onSubmit={connecter}
            >

                <div className="email-container">

                    <label htmlFor="email">
                        Adresse email
                    </label>

                    <input
                        id="email"
                        type="email"
                        value={email}
                        autoComplete="email"
                        onChange={(e) =>
                            setEmail(e.target.value)
                        }
                        required
                    />

                </div>

                <div className="email-container">

                    <label htmlFor="motDePasse">
                        Mot de passe
                    </label>

                    <input
                        id="motDePasse"
                        type="password"
                        value={motDePasse}
                        autoComplete="current-password"
                        onChange={(e) =>
                            setMotDePasse(e.target.value)
                        }
                        required
                    />

                </div>

                {erreur && (

                    <p className="message-erreur">
                        {erreur}
                    </p>

                )}

                <button
                    className="btn-primary"
                    type="submit"
                    disabled={chargement}
                >

                    {chargement
                        ? "Connexion en cours..."
                        : "Se connecter"}

                </button>

            </form>

        </div>
    );
}

export default ConnexionPage;
