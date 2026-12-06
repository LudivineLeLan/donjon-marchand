import { API, apiRequest, readError } from "./api.js";

const elements = {
  catalogueList: document.querySelector("#catalogue-list"),
  catalogueLoading: document.querySelector("#catalogue-loading"),
  appMessage: document.querySelector("#app-message"),
  orderPanel: document.querySelector("#order-panel"),
  cartCount: document.querySelector("#cart-count"),
  cartEmpty: document.querySelector("#cart-empty"),
  cartList: document.querySelector("#cart-list"),
  orderButton: document.querySelector("#order-button"),
  detailPanel: document.querySelector("#item-detail"),
  detailName: document.querySelector("#item-detail-name"),
  detailDescription: document.querySelector("#item-detail-description"),
  detailPrice: document.querySelector("#item-detail-price"),
  detailStock: document.querySelector("#item-detail-stock"),
  detailClose: document.querySelector("#item-detail-close"),
};

let username = "";
let catalogue = [];
let onSessionExpired = () => {};
const cart = new Map();

const canPlaceOrder = () => username === "aventurier" || username === "dragan";

function showMessage(message, isError = false) {
  elements.appMessage.textContent = message;
  elements.appMessage.classList.toggle("notice--error", isError);
  elements.appMessage.hidden = !message;
}

export function showCatalogueMessage(message, isError = false) {
  showMessage(message, isError);
}

function formatPrice(price) {
  return new Intl.NumberFormat("fr-FR", {
    style: "currency",
    currency: "EUR",
  }).format(price);
}

function createItemCard(item) {
  const card = document.createElement("article");
  card.className = "item-card";

  const top = document.createElement("div");
  top.className = "item-card__top";
  const name = document.createElement("h2");
  name.className = "item-card__name";
  name.textContent = item.nom;
  const badge = document.createElement("span");
  badge.className = item.quantiteStock > 0
    ? "item-card__badge"
    : "item-card__badge item-card__badge--empty";
  badge.textContent = item.quantiteStock > 0 ? "En stock" : "Rupture de stock";
  top.append(name, badge);

  const description = document.createElement("p");
  description.className = "item-card__description";
  description.textContent = item.description || "Un objet mystérieux, sans description.";

  const bottom = document.createElement("div");
  bottom.className = "item-card__bottom";
  const details = document.createElement("div");
  const price = document.createElement("div");
  price.className = "item-card__price";
  price.textContent = formatPrice(item.prix);
  const stock = document.createElement("div");
  stock.className = "item-card__stock";
  stock.textContent = item.quantiteStock > 0
    ? `${item.quantiteStock} en stock`
    : "Indisponible";
  details.append(price, stock);
  bottom.append(details);

  const detailButton = document.createElement("button");
  detailButton.className = "button button--quiet";
  detailButton.type = "button";
  detailButton.textContent = "Détails";
  detailButton.setAttribute("aria-label", `Voir le détail de ${item.nom}`);
  detailButton.addEventListener("click", () => showItemDetail(item.id));
  bottom.append(detailButton);

  if (canPlaceOrder()) {
    const addButton = document.createElement("button");
    addButton.className = "button button--primary item-card__add";
    addButton.type = "button";
    addButton.textContent = "Ajouter";
    addButton.disabled = item.quantiteStock <= 0;
    addButton.setAttribute("aria-label", `Ajouter ${item.nom} à la commande`);
    addButton.addEventListener("click", () => addToCart(item));
    bottom.append(addButton);
  }

  card.append(top, description, bottom);
  return card;
}

function renderCatalogue() {
  elements.catalogueList.replaceChildren();
  if (catalogue.length === 0) {
    const empty = document.createElement("p");
    empty.className = "notice";
    empty.textContent = "Le catalogue est vide pour le moment.";
    elements.catalogueList.append(empty);
    return;
  }
  for (const item of catalogue) {
    elements.catalogueList.append(createItemCard(item));
  }
}

function hideItemDetail() {
  elements.detailPanel.hidden = true;
}

async function showItemDetail(itemId) {
  showMessage("");

  try {
    const response = await apiRequest(`${API.catalogue}/${itemId}`);
    if (response.status === 401) {
      onSessionExpired();
      return;
    }
    if (response.status === 403) {
      showMessage("Votre compte n’a pas les droits nécessaires pour consulter cet objet.", true);
      return;
    }
    if (!response.ok) {
      throw new Error(await readError(response, "Le détail de cet objet n’a pas pu être chargé."));
    }

    const item = await response.json();
    elements.detailName.textContent = item.nom;
    elements.detailDescription.textContent = item.description || "Un objet mystérieux, sans description.";
    elements.detailPrice.textContent = formatPrice(item.prix);
    elements.detailStock.textContent = item.quantiteStock > 0
      ? `${item.quantiteStock} en stock`
      : "Rupture de stock";
    elements.detailPanel.hidden = false;
    elements.detailName.focus();
  } catch (error) {
    hideItemDetail();
    showMessage(error instanceof Error ? error.message : "Le détail de cet objet n’a pas pu être chargé.", true);
  }
}

function renderCart() {
  elements.cartList.replaceChildren();
  let totalItems = 0;

  for (const [itemId, quantity] of cart) {
    const item = catalogue.find((entry) => entry.id === itemId);
    if (!item) continue;
    totalItems += quantity;

    const row = document.createElement("li");
    row.className = "order-list__item";
    const itemName = document.createElement("span");
    itemName.textContent = `${item.nom} × ${quantity}`;
    const itemTotal = document.createElement("strong");
    itemTotal.textContent = formatPrice(item.prix * quantity);
    const removeButton = document.createElement("button");
    removeButton.className = "button button--quiet";
    removeButton.type = "button";
    removeButton.textContent = "Retirer";
    removeButton.setAttribute("aria-label", `Retirer un ${item.nom} de la commande`);
    removeButton.addEventListener("click", () => removeFromCart(itemId));
    row.append(itemName, itemTotal, removeButton);
    elements.cartList.append(row);
  }

  elements.cartCount.textContent = `${totalItems} ${totalItems === 1 ? "article" : "articles"}`;
  elements.cartEmpty.hidden = totalItems > 0;
  elements.orderButton.disabled = totalItems === 0;
}

function addToCart(item) {
  const currentQuantity = cart.get(item.id) || 0;
  if (currentQuantity >= item.quantiteStock) {
    showMessage(`Le stock disponible pour ${item.nom} a déjà été ajouté à votre commande.`, true);
    return;
  }
  cart.set(item.id, currentQuantity + 1);
  showMessage("");
  renderCart();
}

function removeFromCart(itemId) {
  const quantity = cart.get(itemId) || 0;
  if (quantity <= 1) cart.delete(itemId);
  else cart.set(itemId, quantity - 1);
  renderCart();
}

async function loadCatalogue(clearMessage = true) {
  elements.catalogueLoading.hidden = false;
  elements.catalogueList.replaceChildren();
  hideItemDetail();
  if (clearMessage) showMessage("");

  try {
    const response = await apiRequest(API.catalogue);
    if (response.status === 401) {
      onSessionExpired();
      return false;
    }
    if (response.status === 403) {
      showMessage("Votre compte n’a pas les droits nécessaires pour consulter le catalogue.", true);
      return false;
    }
    if (!response.ok) {
      throw new Error(await readError(response, "Le catalogue n’a pas pu être chargé."));
    }
    catalogue = await response.json();
    renderCatalogue();
    elements.orderPanel.hidden = !canPlaceOrder();
    if (canPlaceOrder()) renderCart();
    return true;
  } catch (error) {
    showMessage(error instanceof Error ? error.message : "Le catalogue n’a pas pu être chargé.", true);
    return false;
  } finally {
    elements.catalogueLoading.hidden = true;
  }
}

export function refreshCatalogue() {
  return loadCatalogue(false);
}

async function submitOrder() {
  const lignes = [...cart.entries()].map(([objetId, quantite]) => ({ objetId, quantite }));
  if (lignes.length === 0) return;
  elements.orderButton.disabled = true;
  showMessage("");

  try {
    const response = await apiRequest(API.commandes, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ lignes }),
    });
    if (response.status === 401) {
      onSessionExpired();
      return;
    }
    if (response.status === 403) {
      showMessage("Votre compte n’a pas les droits nécessaires pour passer une commande.", true);
      return;
    }
    if (response.status === 409) {
      const message = await readError(response, "Le stock a changé. Vérifiez votre commande.");
      await loadCatalogue();
      showMessage(message, true);
      return;
    }
    if (!response.ok) {
      throw new Error(await readError(response, "La commande n’a pas pu être enregistrée."));
    }

    const order = await response.json();
    cart.clear();
    renderCart();
    await loadCatalogue();
    showMessage(`Commande n°${order.id} enregistrée.`);
  } catch (error) {
    showMessage(error instanceof Error ? error.message : "La commande n’a pas pu être enregistrée.", true);
  } finally {
    elements.orderButton.disabled = cart.size === 0;
  }
}

export function clearCart() {
  cart.clear();
  renderCart();
}

export function initializeCatalogue(currentUsername, handleSessionExpired) {
  username = currentUsername;
  onSessionExpired = handleSessionExpired;
  elements.orderButton.removeEventListener("click", submitOrder);
  elements.orderButton.addEventListener("click", submitOrder);
  elements.detailClose.removeEventListener("click", hideItemDetail);
  elements.detailClose.addEventListener("click", hideItemDetail);
  elements.orderPanel.hidden = !canPlaceOrder();
  return loadCatalogue();
}
