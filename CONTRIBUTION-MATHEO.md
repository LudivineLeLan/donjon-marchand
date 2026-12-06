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

## 4. Sécurisation entre le front et l'API (#12, PR #39)

L'objectif est que seul le front autorisé, avec une session valide, puisse modifier les données de Dragan.

- J'ai ajouté une classe `CorsConfig` qui déclare un bean `CorsConfigurationSource`, sur le modèle vu en cours. Seule l'origine du front est autorisée sur `/api/**`, avec les méthodes `GET`, `POST`, `PUT` et `DELETE`, les en-têtes `Content-Type` et `X-CSRF-TOKEN`, et `allowCredentials` pour que le cookie de session soit accepté.
- L'origine autorisée est lue dans la variable `FRONT_ORIGIN` (`http://localhost:5500` par défaut), ajoutée à `.env.example`. Elle peut donc changer sans modifier le code.
- `SecurityConfig` active cette configuration avec `http.cors(...)`. La protection CSRF reste activée : elle n'est pas désactivée pour faire fonctionner le front.

## 5. Consultation du catalogue (#15, PR #40)

L'objectif est qu'un aventurier puisse consulter les objets proposés par Dragan, ainsi que le détail d'un objet.

- Côté back, les routes `GET /api/objets` et `GET /api/objets/{id}` existaient déjà. J'ai ajouté des tests pour chaque critère d'acceptation de l'US.
- Côté front, j'ai complété l'interface réalisée par Ludivine en suivant ses conventions (modules ES, classes BEM, variables CSS). Chaque objet du catalogue a un bouton « Détails » qui appelle `GET /api/objets/{id}` et affiche le nom, la description, le prix et le stock dans un panneau dédié.
- Si l'objet n'existe plus, le message renvoyé par l'API est affiché. Une session expirée (`401`) renvoie vers la connexion, et un accès refusé (`403`) affiche un message adapté.

## 6. Documentation du projet (#23, PR #41)

J'ai mis à jour le README pour qu'une personne qui découvre le projet puisse l'installer, le lancer et le tester sans aide :
- un badge indiquant l'état de la CI, et une présentation de la stack.
- les commandes de lancement local et Docker, pour Windows et pour Linux / macOS. J'ai ajouté la construction du jar avant `docker build`, qui manquait alors que l'image en a besoin.
- un tableau de tous les endpoints avec les rôles autorisés, et la liste des codes d'erreur renvoyés.
- une section sur les tests et le rapport de couverture JaCoCo.

## 7. Difficultés rencontrées et solutions apportées

- Une commande dépend de l'entité `Objet`, qui n'était pas encore sur `main` au départ. J'ai d'abord créé ma branche à partir de `crud`, puis je l'ai rebasée sur `main` une fois le CRUD des objets fusionné. Ainsi, la branche ne contient que mes changements.
- Après la fusion de l'authentification, les routes `/api/**` sont réservées au rôle `MARCHAND` et protégées par CSRF. J'ai adapté mes tests avec `@WithMockUser(roles = "MARCHAND")` et `.with(csrf())`.
- La configuration attend la variable `MARCHAND_PASSWORD`. La CI utilise une valeur factice, jamais un vrai mot de passe.
- La CI de la PR #27 a révélé que `SecurityConfig` ne compilait plus sur `main` après une fusion (imports en double et méthode en dehors de la classe). Je l'ai corrigé, et j'ai adapté les tests d'intégration des objets à l'authentification (rôle `MARCHAND` et jeton CSRF). Les 21 tests passent désormais dans la CI.
- La PR #35 de Ludivine (front et catalogue de démonstration) était en conflit avec `main` sur `README.md` et `CONTRIBUTION-LUDIVINE.md`. J'ai fusionné `main` dans sa branche en conservant le contenu des deux côtés. La CI a ensuite révélé un conflit entre deux fonctionnalités : le catalogue de démonstration crée l'objet `1`, qu'un test de sécurité utilisait comme objet inexistant. J'ai remplacé cet identifiant par un identifiant réellement inexistant, et les 31 tests sont repassés au vert.

## 8. Tests et validation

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

Pour l'US #12, j'ai ajouté `CorsConfigTests`. Ces tests vérifient :
- une requête depuis l'origine du front est autorisée, avec les cookies.
- une requête depuis une autre origine est bloquée par CORS (`403`).
- une requête sans session est refusée (`401`).
- une requête qui modifie une donnée sans jeton CSRF est refusée (`403`).

Pour l'US #15, j'ai complété `ObjetControllerTests`. Ces tests vérifient :
- un catalogue vide renvoie une liste vide, sans erreur.
- le détail d'un objet renvoie son nom, sa description, son prix et son stock.
- un objet inexistant renvoie une erreur `404` avec un message.
- un aventurier peut consulter le catalogue et le détail d'un objet.

## 9. Bilan personnel

Je suis content d'avoir découvert une nouvelle stack avec ce projet : Java, Spring Boot, Spring Security et JPA. J'ai aussi travaillé comme en équipe professionnelle, avec des User Stories, des tickets, des branches et des pull requests relues.

- La CI et les tests m'ont permis de repérer les erreurs tôt et de modifier le code sans crainte.
- J'ai progressé sur Git : rebase, résolution de conflits, branches courtes.

Pour mes prochains projets, je préfère toutefois revenir à l'écosystème JavaScript que j'utilise habituellement : Vue, Angular, React, Next.js et Vite. Je le maîtrise mieux, je comprends plus facilement ce qui se passe et je suis plus efficace pour développer et corriger.
