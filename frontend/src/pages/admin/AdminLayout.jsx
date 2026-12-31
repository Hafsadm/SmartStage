import React from "react";
import { BrowserRouter, Navigate, NavLink, Route, Routes } from "react-router-dom";
import AdminStatsPage from "./AdminStatsPage.jsx";
import AdminScrapingPage from "./AdminScrapingPage.jsx";
import AdminMatchingPage from "./AdminMatchingPage.jsx";
import AdminCataloguePage from "./AdminCataloguePage.jsx";
import "./admin.css";

const PAGES = [
    ["/admin/stats", "Statistiques", AdminStatsPage],
    ["/admin/scraping", "Scraping", AdminScrapingPage],
    ["/admin/matching", "Matching", AdminMatchingPage],
    ["/admin/catalogue", "Catalogue", AdminCataloguePage]
];

function AdminLayout({ session, onDeconnexion }) {
    function deconnecter() {
        window.history.replaceState(null, "", "/");
        onDeconnexion();
    }

    return (
        <BrowserRouter>
            <div className="app">
                <header className="navbar">
                    <h1>SmartStage Admin</h1>
                    <nav className="admin-nav">
                        {PAGES.map(([path, label]) => (
                            <NavLink key={path} to={path}>{label}</NavLink>
                        ))}
                        <button onClick={deconnecter}>Déconnexion</button>
                    </nav>
                </header>
                <main className="container">
                    <Routes>
                        {PAGES.map(([path, , Page]) => (
                            <Route key={path} path={path} element={<Page token={session.token} />} />
                        ))}
                        <Route path="*" element={<Navigate to="/admin/stats" replace />} />
                    </Routes>
                </main>
            </div>
        </BrowserRouter>
    );
}

export default AdminLayout;
