
async function requeteApi(url, token, options = {}) {

    if (!token) {
        throw new Error("Authentification obligatoire");
    }

    const response = await fetch(url, {

        ...options,

        headers: {

            "Content-Type": "application/json",

            "Authorization": `Bearer ${token}`

        }

    });

    const data = await response.json().catch(() => null);

    if (!response.ok) {

        throw new Error(

            data?.erreur ||
            `Erreur HTTP ${response.status}`

        );

    }

    return data;
}

// Generation de la lettre personnalisee

export async function genererLettre(offreId, token) {

    return requeteApi(`/api/lettre/${offreId}`, token, {

        method: "POST"

    });

}

// Confirmation de la candidature

export async function confirmerCandidature(
    offreId,
    lettre,
    token
) {

    return requeteApi("/api/postuler", token, {

        method: "POST",

        body: JSON.stringify({

            offreId,

            lettre

        })

    });

}

// Recuperation de l'historique

export async function chargerHistorique(token) {

    return requeteApi("/api/historique", token, {

        method: "GET"

    });

}