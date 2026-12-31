export async function adminApi(token, path, method = "GET", body) {
    const response = await fetch(`/api/admin${path}`, {
        method,
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: body ? JSON.stringify(body) : undefined
    });
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        const error = new Error(data?.erreur || data?.message || `Erreur HTTP ${response.status}`);
        error.status = response.status;
        throw error;
    }
    return data;
}
