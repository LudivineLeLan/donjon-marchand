export const API = {
  csrf: "/api/csrf",
  login: "/api/login",
  logout: "/api/logout",
  catalogue: "/api/objets",
  commandes: "/api/commandes",
};

let csrfToken = null;

export async function getCsrfToken() {
  const response = await fetch(API.csrf, { credentials: "include" });
  if (!response.ok) {
    throw new Error("Impossible de préparer la session sécurisée. Réessayez.");
  }
  csrfToken = (await response.text()).trim();
  if (!csrfToken) {
    throw new Error("Le serveur n’a pas fourni de jeton de sécurité.");
  }
  return csrfToken;
}

export async function apiRequest(url, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = new Headers(options.headers || {});
  if (["POST", "PUT", "DELETE"].includes(method)) {
    headers.set("X-CSRF-TOKEN", csrfToken || await getCsrfToken());
  }
  return fetch(url, {
    ...options,
    method,
    headers,
    credentials: "include",
  });
}

export async function readError(response, fallback) {
  const text = await response.text();
  if (!text) return fallback;

  try {
    const body = JSON.parse(text);
    return typeof body.message === "string" && body.message.trim()
      ? body.message
      : fallback;
  } catch {
    return text;
  }
}

export async function refreshCsrfToken() {
  csrfToken = null;
  return getCsrfToken();
}
