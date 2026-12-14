import { buildOffresQueryString } from "./matchingHelpers.js";

async function requeteJson(url, token, options = {}) {
    const headers = { ...(options.headers || {}) };
    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }
    if (!(options.body instanceof FormData) && !headers["Content-Type"]) {
        headers["Content-Type"] = "application/json";
    }

    const response = await fetch(url, {
        ...options,
        headers
    });

    const data = await response.json().catch(() => null);
    if (!response.ok) {
        throw new Error(data?.erreur || data?.message || `Erreur HTTP ${response.status}`);
    }
    return data;
}

export function fetchOffres(token, filters = {}) {
    const qs = buildOffresQueryString(filters);
    return requeteJson(`/api/offres${qs}`, token, { method: "GET" });
}

export function refreshOffres(token) {
    return requeteJson("/api/offres/refresh", token, { method: "POST" });
}

export function fetchSkillsCatalog(token) {
    return requeteJson("/api/offres/skills", token, { method: "GET" });
}

export function fetchProfil(token) {
    return requeteJson("/api/profil", token, { method: "GET" });
}

export function updateProfil(token, payload) {
    return requeteJson("/api/profil", token, {
        method: "PUT",
        body: JSON.stringify(payload)
    });
}

export function uploadCvPdf(token, file) {
    const formData = new FormData();
    formData.append("file", file);
    return requeteJson("/api/profil/cv", token, {
        method: "POST",
        body: formData
    });
}

export function registerEtudiant(payload) {
    return requeteJson("/api/auth/register", null, {
        method: "POST",
        body: JSON.stringify(payload)
    });
}

export function loginEtudiant(payload) {
    return requeteJson("/api/auth/login", null, {
        method: "POST",
        body: JSON.stringify(payload)
    });
}
