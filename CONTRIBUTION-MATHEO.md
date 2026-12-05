# Note de contribution

## 1. Organisation et suivi du projet

### Rédaction des User Stories

Avec Ludivine, nous avons défini les User Stories du projet. J'ai ensuite rédigé une User Story complète en commentaire de chaque issue du GitHub Project (#6 à #25).

Chaque User Story suit le format « En tant que… je veux… afin de… » et contient :
- des critères d'acceptation vérifiables, avec les codes HTTP attendus (`400`, `401`, `403`, `404`, `409`).
- une section technique lorsque c'est utile (endpoints, classes concernées).
- une priorité selon la méthode MoSCoW.
- une estimation de complexité en story points.

Les issues techniques (sécurité, tests, CORS et CSRF, README) sont aussi formulées du point de vue d'un utilisateur : Dragan, un aventurier ou un membre de l'équipe.

### Estimation des tickets

Chaque issue porte un label de poids entre `0.5` et `3` (`0.5`, `1`, `2`, `3`), qui correspond à l'estimation indiquée dans sa User Story. Le tableau permet ainsi de voir rapidement la charge restante.

## 2. Développement du CRUD des commandes (#19, #20, PR #27)

Je me suis chargé du développement des commandes dans le backend, sur la branche `feature/commande`, intégré via la pull request #27, relue par Ludivine avant fusion.

L'objectif est de permettre à un aventurier de commander des objets du catalogue de Dragan, et à Dragan de consulter les commandes passées.

Les fonctionnalités sont accessibles via l'API REST `/api/commandes` :
- `POST /api/commandes` permet de passer une commande et renvoie le statut `201 Created`.
- `GET /api/commandes` permet de consulter toutes les commandes, avec leurs lignes.
- `GET /api/commandes/{id}` permet de consulter une commande.

Le code suit le même découpage en couches que le CRUD des objets : Entity, Repository, Service, Controller et DTO.

### Modélisation de `LigneCommande`

- `Commande` contient une date de création, un statut (`EN_ATTENTE`, `ANNULEE`) et une liste de lignes.
- `LigneCommande` est l'entité d'association entre une commande et un objet. Elle contient une quantité et un prix unitaire.
- Le prix unitaire est **figé au moment de la commande** : si Dragan modifie ensuite le prix d'un objet, les commandes déjà passées ne changent pas.
- Les lignes sont enregistrées en même temps que la commande (`cascade = CascadeType.ALL`).

### Règles métier et validation

- `CommandeCreationDTO` exige au moins une ligne (`@NotEmpty`). Chaque ligne exige un objet et une quantité strictement positive (`@NotNull`, `@Positive`).
- Si l'objet n'existe pas, la commande est refusée avec une erreur `404 Not Found`.
- Si le stock est insuffisant, la commande est refusée avec une erreur `409 Conflict`. Sinon, la quantité commandée est retirée du stock.
- La création est faite dans une transaction (`@Transactional`) : si une seule ligne est refusée, rien n'est enregistré.
- Les erreurs passent par le gestionnaire `ApiExceptionHandler` déjà en place, et le message est renvoyé en JSON.

## 3. Intégration continue et mises à jour automatiques (PR #27)

J'ai mis en place une CI avec GitHub Actions (`.github/workflows/ci.yml`). Elle se lance sur chaque pull request et sur chaque push sur `main` :
- elle exécute tous les tests (unitaires et d'intégration) avec Java 25.
- elle génère un rapport de couverture avec JaCoCo, affiche le pourcentage de lignes couvertes et publie les rapports.
- elle vérifie que l'image Docker se construit.

J'ai aussi configuré Dependabot (`.github/dependabot.yml`). Chaque semaine, il ouvre des pull requests de mise à jour pour les dépendances Maven, les GitHub Actions et l'image Docker.

## 4. Difficultés rencontrées et solutions apportées

- Une commande dépend de l'entité `Objet`, qui n'était pas encore sur `main` au départ. J'ai d'abord créé ma branche à partir de `crud`, puis je l'ai rebasée sur `main` une fois le CRUD des objets fusionné. Ainsi, la branche ne contient que mes changements.
- Après la fusion de l'authentification, les routes `/api/**` sont réservées au rôle `MARCHAND` et protégées par CSRF. J'ai adapté mes tests avec `@WithMockUser(roles = "MARCHAND")` et `.with(csrf())`.
- La configuration attend la variable `MARCHAND_PASSWORD`. La CI utilise une valeur factice, jamais un vrai mot de passe.
- La CI de la PR #27 a révélé que `SecurityConfig` ne compilait plus sur `main` après une fusion (imports en double et méthode en dehors de la classe). Je l'ai corrigé, et j'ai adapté les tests d'intégration des objets à l'authentification (rôle `MARCHAND` et jeton CSRF). Les 21 tests passent désormais dans la CI.

## 5. Tests et validation

J'ai ajouté des tests unitaires dans `CommandeServiceTest`, avec JUnit et Mockito (repository mocké, sans base de données). Ils vérifient :
- le cas nominal : le prix est figé et le stock est retiré.
- le cas limite : commander exactement le stock restant est accepté.
- le scénario d'erreur : une commande au-delà du stock est refusée et rien n'est enregistré.
- la consultation d'une commande inexistante lève une erreur `404`.

J'ai ajouté des tests d'intégration dans `CommandeControllerTests`, avec Spring Boot, MockMvc et la base H2. Ils vérifient :
- la création d'une commande avec ses lignes, son statut, et la mise à jour du stock.
- le rejet d'une commande vide ou avec une quantité nulle (`400`).
- le rejet d'une commande d'un objet inexistant (`404`) ou au-delà du stock (`409`).
- la consultation de la liste des commandes et d'une commande inexistante (`404`).

## 6. Bilan personnel
A compléter à la fin du projet.
