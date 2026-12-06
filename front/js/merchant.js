import { API, apiRequest, readError } from "./api.js";
import { refreshCatalogue, showCatalogueMessage } from "./catalogue.js";

const elements = {
  navigation: document.querySelector("#merchant-nav"),
  navigationLinks: [...document.querySelectorAll("[data-merchant-view]")],
  storefront: document.querySelector("#storefront-view"),
  inventory: document.querySelector("#inventory-view"),
  orders: document.querySelector("#orders-view"),
  itemForm: document.querySelector("#item-form"),
  itemFormTitle: document.querySelector("#item-form-title"),
  itemFormSubmit: document.querySelector("#item-form-submit"),
  itemFormCancel: document.querySelector("#item-form-cancel"),
  inventoryList: document.querySelector("#inventory-list"),
  ordersList: document.querySelector("#orders-list"),
};

let onSessionExpired = () => {};
let editingItemId = null;
let listenersInitialized = false;

const formatPrice = (price) => new Intl.NumberFormat("fr-FR", {
  style: "currency",
  currency: "EUR",
}).format(price);

function createElement(tag, className, text) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  if (text !== undefined) element.textContent = text;
  return element;
}

function handleResponseError(response) {
  if (response.status === 401) {
    onSessionExpired();
    return true;
  }
  if (response.status === 403) {
    showCatalogueMessage("Votre compte n’a pas les droits nécessaires pour effectuer cette action.", true);
    return true;
  }
  return false;
}

async function loadInventory() {
  elements.inventoryList.replaceChildren(createElement("p", "catalogue__loading", "Le registre est en cours de consultation…"));
  try {
    const response = await apiRequest(API.catalogue);
    if (handleResponseError(response)) return false;
    if (!response.ok) throw new Error(await readError(response, "Le catalogue n’a pas pu être chargé."));
    renderInventory(await response.json());
    return true;
  } catch (error) {
    elements.inventoryList.replaceChildren();
    showCatalogueMessage(error instanceof Error ? error.message : "Le catalogue n’a pas pu être chargé.", true);
    return false;
  }
}

function renderInventory(items) {
  elements.inventoryList.replaceChildren();
  if (items.length === 0) {
    elements.inventoryList.append(createElement("p", "notice", "Aucun objet au catalogue pour le moment."));
    return;
  }

  for (const item of items) {
    const card = createElement("article", "merchant-card");
    const heading = createElement("div", "merchant-card__heading");
    heading.append(
      createElement("h2", "merchant-card__title", item.nom),
      createElement("span", "merchant-card__meta", `${formatPrice(item.prix)} · ${item.quantiteStock} en stock`),
    );
    card.append(heading);
    if (item.description) card.append(createElement("p", "merchant-card__description", item.description));

    const actions = createElement("div", "merchant-card__actions");
    const editButton = createElement("button", "button button--quiet merchant-card__edit", "Modifier");
    editButton.type = "button";
    editButton.addEventListener("click", () => startEditing(item));
    const deleteButton = createElement("button", "button button--quiet merchant-card__delete", "Supprimer");
    deleteButton.type = "button";
    deleteButton.setAttribute("aria-label", `Supprimer ${item.nom}`);
    deleteButton.addEventListener("click", () => deleteItem(item));
    actions.append(editButton, deleteButton);
    card.append(actions);
    elements.inventoryList.append(card);
  }
}

function startEditing(item) {
  editingItemId = item.id;
  elements.itemForm.elements.nom.value = item.nom;
  elements.itemForm.elements.description.value = item.description || "";
  elements.itemForm.elements.prix.value = item.prix;
  elements.itemForm.elements.quantiteStock.value = item.quantiteStock;
  elements.itemFormTitle.textContent = `Modifier ${item.nom}`;
  elements.itemFormSubmit.textContent = "Enregistrer les modifications";
  elements.itemFormCancel.hidden = false;
  elements.itemForm.elements.nom.focus();
}

function resetItemForm() {
  editingItemId = null;
  elements.itemForm.reset();
  elements.itemFormTitle.textContent = "Ajouter un objet";
  elements.itemFormSubmit.textContent = "Ajouter l’objet";
  elements.itemFormCancel.hidden = true;
}

async function saveItem(event) {
  event.preventDefault();
  const formData = new FormData(elements.itemForm);
  const item = {
    nom: String(formData.get("nom")).trim(),
    description: String(formData.get("description") || "").trim(),
    prix: Number(formData.get("prix")),
    quantiteStock: Number(formData.get("quantiteStock")),
  };
  const itemId = editingItemId;
  elements.itemFormSubmit.disabled = true;

  try {
    const response = await apiRequest(itemId ? `${API.catalogue}/${itemId}` : API.catalogue, {
      method: itemId ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(item),
    });
    if (handleResponseError(response)) return;
    if (!response.ok) throw new Error(await readError(response, "L’objet n’a pas pu être enregistré."));
    resetItemForm();
    const refreshed = await Promise.all([loadInventory(), refreshCatalogue()]);
    if (refreshed.every(Boolean)) {
      showCatalogueMessage(itemId ? "Objet modifié dans le catalogue." : "Objet ajouté au catalogue.");
    }
  } catch (error) {
    showCatalogueMessage(error instanceof Error ? error.message : "L’objet n’a pas pu être enregistré.", true);
  } finally {
    elements.itemFormSubmit.disabled = false;
  }
}

async function deleteItem(item) {
  if (!window.confirm(`Supprimer « ${item.nom} » du catalogue ?`)) return;
  try {
    const response = await apiRequest(`${API.catalogue}/${item.id}`, { method: "DELETE" });
    if (handleResponseError(response)) return;
    if (!response.ok) throw new Error(await readError(response, "L’objet n’a pas pu être supprimé."));
    if (editingItemId === item.id) resetItemForm();
    const refreshed = await Promise.all([loadInventory(), refreshCatalogue()]);
    if (refreshed.every(Boolean)) showCatalogueMessage("Objet supprimé du catalogue.");
  } catch (error) {
    showCatalogueMessage(error instanceof Error ? error.message : "L’objet n’a pas pu être supprimé.", true);
  }
}

function displayDate(date) {
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(date));
}

function displayStatus(status) {
  return status === "EN_ATTENTE" ? "En attente" : status === "ANNULEE" ? "Annulée" : status;
}

function orderTotal(order) {
  return order.lignes.reduce((total, line) => total + line.quantite * line.prixUnitaire, 0);
}

async function loadOrders() {
  elements.ordersList.replaceChildren(createElement("p", "catalogue__loading", "Les commandes arrivent…"));
  try {
    const response = await apiRequest(API.commandes);
    if (handleResponseError(response)) return;
    if (!response.ok) throw new Error(await readError(response, "Les commandes n’ont pas pu être chargées."));
    renderOrders(await response.json());
  } catch (error) {
    elements.ordersList.replaceChildren();
    showCatalogueMessage(error instanceof Error ? error.message : "Les commandes n’ont pas pu être chargées.", true);
  }
}

function renderOrders(orders) {
  elements.ordersList.replaceChildren();
  if (orders.length === 0) {
    elements.ordersList.append(createElement("p", "notice", "Aucune commande n’a encore été passée."));
    return;
  }

  for (const order of orders) {
    const card = createElement("article", "merchant-card");
    const heading = createElement("div", "merchant-card__heading");
    heading.append(
      createElement("h2", "merchant-card__title", `Commande n°${order.id}`),
      createElement("span", "merchant-card__meta", displayStatus(order.statut)),
    );
    const summary = createElement("p", "merchant-card__description",
      `${displayDate(order.dateCreation)} · ${order.lignes.length} ${order.lignes.length === 1 ? "article" : "articles"} · ${formatPrice(orderTotal(order))}`);
    const detailButton = createElement("button", "button button--quiet", "Voir le détail");
    detailButton.type = "button";
    detailButton.addEventListener("click", () => showOrderDetails(order.id));
    card.append(heading, summary, detailButton);
    elements.ordersList.append(card);
  }
}

async function showOrderDetails(orderId) {
  try {
    const response = await apiRequest(`${API.commandes}/${orderId}`);
    if (handleResponseError(response)) return;
    if (!response.ok) throw new Error(await readError(response, "Le détail de la commande n’a pas pu être chargé."));
    renderOrderDetails(await response.json());
  } catch (error) {
    showCatalogueMessage(error instanceof Error ? error.message : "Le détail de la commande n’a pas pu être chargé.", true);
  }
}

function renderOrderDetails(order) {
  const previousDetail = elements.ordersList.querySelector(".order-detail");
  if (previousDetail) previousDetail.remove();
  const panel = document.createElement("section");
  panel.className = "panel order-detail";
  panel.setAttribute("aria-labelledby", "order-detail-heading");
  const heading = createElement("div", "item-detail__heading");
  const titleGroup = document.createElement("div");
  titleGroup.append(
    createElement("p", "eyebrow", `Commande du ${displayDate(order.dateCreation)}`),
    createElement("h2", "", `Commande n°${order.id}`),
  );
  titleGroup.querySelector("h2").id = "order-detail-heading";
  const closeButton = createElement("button", "button button--quiet", "Fermer");
  closeButton.type = "button";
  closeButton.addEventListener("click", () => panel.remove());
  heading.append(titleGroup, closeButton);
  panel.append(heading, createElement("p", "merchant-card__meta", `Statut : ${displayStatus(order.statut)}`));

  const lines = document.createElement("ul");
  lines.className = "order-list";
  for (const line of order.lignes) {
    const row = createElement("li", "order-list__item");
    row.append(
      createElement("span", "", `${line.nomObjet} × ${line.quantite}`),
      createElement("strong", "", formatPrice(line.prixUnitaire * line.quantite)),
    );
    lines.append(row);
  }
  panel.append(lines, createElement("p", "order-detail__total", `Total : ${formatPrice(orderTotal(order))}`));
  elements.ordersList.prepend(panel);
  panel.scrollIntoView({ block: "start" });
}

function showView(viewName) {
  const views = {
    storefront: elements.storefront,
    inventory: elements.inventory,
    orders: elements.orders,
  };
  if (!views[viewName]) return;

  for (const [name, view] of Object.entries(views)) {
    view.hidden = name !== viewName;
  }
  for (const link of elements.navigationLinks) {
    if (link.dataset.merchantView === viewName) link.setAttribute("aria-current", "page");
    else link.removeAttribute("aria-current");
  }

  if (viewName === "inventory") loadInventory();
  if (viewName === "orders") loadOrders();
}

export function initializeMerchant(sessionExpired) {
  onSessionExpired = sessionExpired;
  elements.navigation.hidden = false;
  if (!listenersInitialized) {
    elements.navigation.addEventListener("click", (event) => {
      const link = event.target.closest("[data-merchant-view]");
      if (link) showView(link.dataset.merchantView);
    });
    elements.itemForm.addEventListener("submit", saveItem);
    elements.itemFormCancel.addEventListener("click", resetItemForm);
    listenersInitialized = true;
  }
  showView("storefront");
}

export function hideMerchantNavigation() {
  elements.navigation.hidden = true;
  elements.navigationLinks.forEach((link) => link.removeAttribute("aria-current"));
  elements.inventory.hidden = true;
  elements.orders.hidden = true;
  elements.storefront.hidden = false;
  resetItemForm();
}
