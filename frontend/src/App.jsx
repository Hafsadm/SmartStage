
import React, { useState } from "react";
import LettrePage from "./pages/LettrePage.jsx";
import HistoriquePage from "./pages/HistoriquePage.jsx";

function App() {

    const [page, setPage] = useState("lettre");

    return (
        <div className="app">

            <header className="navbar">

                <h1>SmartStage</h1>

                <nav>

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

                </nav>

            </header>

            <main className="container">

                {page === "lettre" && (
                    <LettrePage />
                )}

                {page === "historique" && (
                    <HistoriquePage />
                )}

            </main>

        </div>
    );
}

export default App;
