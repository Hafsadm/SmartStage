
import React, { useState } from "react";

import ConnexionPage from "./pages/ConnexionPage.jsx";
import LettrePage from "./pages/LettrePage.jsx";
import HistoriquePage from "./pages/HistoriquePage.jsx";

function App() {

    const [page, setPage] = useState("lettre");

    const [session, setSession] = useState(null);

    // 1. Connexion de l'etudiant

    function connecter(data) {

        setSession(data);

        setPage("lettre");
    }

    // 2. Deconnexion de l'etudiant

    function deconnecter() {

        setSession(null);

        setPage("lettre");
    }

    return (

        <div className="app">

            <header className="navbar">

                <h1>SmartStage</h1>

                {session && (

                    <nav>

                        <button
                            className={
                                page === "lettre" ? "active" : ""
                            }
                            onClick={() => setPage("lettre")}
                        >
                            Lettre de motivation
                        </button>

                        <button
                            className={
                                page === "historique" ? "active" : ""
                            }
                            onClick={() => setPage("historique")}
                        >
                            Historique
                        </button>

                        <button onClick={deconnecter}>
                            Déconnexion
                        </button>

                    </nav>

                )}

            </header>

            <main className="container">

                {!session ? (

                    <ConnexionPage
                        onConnexion={connecter}
                    />

                ) : (

                    <>

                        <p>
                            Bienvenue{" "}
                            {session.etudiant?.prenom}{" "}
                            {session.etudiant?.nom}
                        </p>

                        {page === "lettre" && (

                            <LettrePage
                                token={session.token}
                            />

                        )}

                        {page === "historique" && (

                            <HistoriquePage
                                token={session.token}
                            />

                        )}

                    </>

                )}

            </main>

        </div>
    );
}

export default App;
