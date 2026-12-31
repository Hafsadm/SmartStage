import React, { useState } from "react";
import ConnexionPage from "./pages/ConnexionPage.jsx";
import OffresDashboardPage from "./pages/OffresDashboardPage.jsx";
import ProfilPage from "./pages/ProfilPage.jsx";
import LettrePage from "./pages/LettrePage.jsx";
import HistoriquePage from "./pages/HistoriquePage.jsx";
import AdminLayout from "./pages/admin/AdminLayout.jsx";

function App() {
    const [page, setPage] = useState("offres");
    const [session, setSession] = useState(null);
    const [selectedOffreId, setSelectedOffreId] = useState(null);

    function connecter(data) {
        setSession(data);
        setSelectedOffreId(null);
        setPage("offres");
    }

    function deconnecter() {
        setSession(null);
        setSelectedOffreId(null);
        setPage("offres");
    }

    function ouvrirLettrePourOffre(offre) {
        setSelectedOffreId(offre?.id || null);
        setPage("lettre");
    }

    if (session?.etudiant?.role === "ADMIN") {
        return <AdminLayout session={session} onDeconnexion={deconnecter} />;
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
                        <button
                            className={page === "lettre" ? "active" : ""}
                            onClick={() => setPage("lettre")}
                        >
                            Lettre de motivation
                        </button>
                        <button
                            className={page === "historique" ? "active" : ""}
                            onClick={() => setPage("historique")}
                        >
                            Historique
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
                                onSelectOffre={ouvrirLettrePourOffre}
                            />
                        )}

                        {page === "profil" && (
                            <ProfilPage
                                token={session.token}
                                onGoToOffres={() => setPage("offres")}
                            />
                        )}

                        {page === "lettre" && (
                            <LettrePage
                                token={session.token}
                                selectedOffreId={selectedOffreId}
                                onBackToOffres={() => setPage("offres")}
                            />
                        )}

                        {page === "historique" && (
                            <HistoriquePage token={session.token} />
                        )}
                    </>
                )}
            </main>
        </div>
    );
}

export default App;
