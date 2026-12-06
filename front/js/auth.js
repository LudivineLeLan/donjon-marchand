import { API, apiRequest, getCsrfToken, refreshCsrfToken } from "./api.js";

export async function login(username, password) {
  await getCsrfToken();
  const body = new URLSearchParams({ username, password });
  const response = await apiRequest(API.login, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body,
  });

  if (response.ok) {
    await refreshCsrfToken();
  }
  return response;
}

export function logout() {
  return apiRequest(API.logout, { method: "POST" });
}
