import React, { useState } from "react";
import ConnexionPage from "./pages/ConnexionPage.jsx";
import OffresDashboardPage from "./pages/OffresDashboardPage.jsx";
import ProfilPage from "./pages/ProfilPage.jsx";

function App() {
    const [page, setPage] = useState("offres");
    const [session, setSession] = useState(null);

    function connecter(data) {
        setSession(data);
        setPage("offres");
    }

    function deconnecter() {
        setSession(null);
        setPage("offres");
    }

    return (
        <div className="app">
            <header className="navbar">
                <h1>SmartStage</h1>

                {session && (
                    <nav>
                        <button
                            className={page === "offres" ? "active" : ""}
                            onClick={() => setPage("offres")}
                        >
                            Offres &amp; Matching
                        </button>
                        <button
                            className={page === "profil" ? "active" : ""}
                            onClick={() => setPage("profil")}
                        >
                            Mon Profil / CV
                        </button>
                        <button onClick={deconnecter}>Déconnexion</button>
                    </nav>
                )}
            </header>

            <main className="container">
                {!session ? (
                    <ConnexionPage onConnexion={connecter} />
                ) : (
                    <>
                        <p className="welcome-line">
                            Bienvenue{" "}
                            <strong>
                                {session.etudiant?.prenom} {session.etudiant?.nom}
                            </strong>
                        </p>

                        {page === "offres" && (
                            <OffresDashboardPage
                                token={session.token}
                                onGoToProfil={() => setPage("profil")}
                            />
                        )}

                        {page === "profil" && (
                            <ProfilPage
                                token={session.token}
                                onGoToOffres={() => setPage("offres")}
                            />
                        )}
                    </>
                )}
            </main>
        </div>
    );
}

export default App;
