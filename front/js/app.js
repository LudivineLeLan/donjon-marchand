import { login, logout } from "./auth.js";
import { clearCart, initializeCatalogue, showCatalogueMessage } from "./catalogue.js";
import { hideMerchantNavigation, initializeMerchant } from "./merchant.js";
import { readError } from "./api.js";

const elements = {
  loginPanel: document.querySelector("#login-panel"),
  loginForm: document.querySelector("#login-form"),
  loginMessage: document.querySelector("#login-message"),
  cataloguePanel: document.querySelector("#catalogue-panel"),
  sessionActions: document.querySelector("#session-actions"),
  sessionGreeting: document.querySelector("#session-greeting"),
  logoutButton: document.querySelector("#logout-button"),
};

function showLogin(message = "") {
  sessionStorage.removeItem("donjon.username");
  clearCart();
  elements.loginPanel.hidden = false;
  elements.cataloguePanel.hidden = true;
  elements.sessionActions.hidden = true;
  elements.loginMessage.textContent = message;
  elements.loginMessage.hidden = !message;
  elements.loginForm.elements.password.value = "";
  elements.loginForm.elements.username.focus();
  hideMerchantNavigation();
}

async function enterCatalogue(username) {
  sessionStorage.setItem("donjon.username", username);
  elements.loginPanel.hidden = true;
  elements.cataloguePanel.hidden = false;
  elements.sessionActions.hidden = false;
  elements.sessionGreeting.textContent = username === "dragan"
    ? "Comptoir du marchand"
    : "Bienvenue, aventurier";
  if (username === "dragan") initializeMerchant(() => showLogin("Votre session a expiré. Veuillez vous reconnecter."));
  else hideMerchantNavigation();
  await initializeCatalogue(username, () => showLogin("Votre session a expiré. Veuillez vous reconnecter."));
}

async function handleLogin(event) {
  event.preventDefault();
  elements.loginMessage.hidden = true;
  const formData = new FormData(elements.loginForm);
  const username = String(formData.get("username") || "").trim();
  const password = String(formData.get("password") || "");
  const submitButton = elements.loginForm.querySelector('button[type="submit"]');
  submitButton.disabled = true;

  try {
    const response = await login(username, password);
    if (response.status === 401) {
      elements.loginMessage.textContent = "Nom d’utilisateur ou mot de passe incorrect.";
      elements.loginMessage.hidden = false;
      return;
    }
    if (!response.ok) {
      throw new Error(await readError(response, "La connexion a échoué. Réessayez."));
    }
    elements.loginForm.elements.password.value = "";
    await enterCatalogue(username);
  } catch (error) {
    elements.loginMessage.textContent = error instanceof Error ? error.message : "La connexion a échoué. Réessayez.";
    elements.loginMessage.hidden = false;
  } finally {
    submitButton.disabled = false;
  }
}

async function handleLogout() {
  elements.logoutButton.disabled = true;
  try {
    const response = await logout();
    if (!response.ok && response.status !== 401) {
      throw new Error(await readError(response, "La déconnexion a échoué. Réessayez."));
    }
    showLogin("Vous êtes déconnecté.");
  } catch (error) {
    showCatalogueMessage(error instanceof Error ? error.message : "La déconnexion a échoué. Réessayez.", true);
  } finally {
    elements.logoutButton.disabled = false;
  }
}

elements.loginForm.addEventListener("submit", handleLogin);
elements.logoutButton.addEventListener("click", handleLogout);

const previousUsername = sessionStorage.getItem("donjon.username");
if (previousUsername === "dragan" || previousUsername === "aventurier") {
  enterCatalogue(previousUsername);
} else {
  showLogin();
}
