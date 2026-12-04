
# Note de contribution

## 1. Organisation et suivi du projet

### Création du GitHub Project

J'ai pris en charge la création et la configuration du GitHub Project afin de centraliser le suivi du développement et la répartition des tâches.

L'objectif est de disposer d'un espace commun permettant de visualiser les différentes US, leur état d'avancement et les contributions de chaque membre de l'équipe.

Le tableau s'appuie sur les GitHub Issues pour suivre les User Stories et les Pull Requests pour suivre les modifications proposées dans le code.

### Définition des User Stories

Avec Mathéo, nous avons travaillé sur la définition des User Stories afin de formaliser les besoins fonctionnels du projet.

Ce travail a consisté à identifier les fonctionnalités attendues, à les traduire en User Stories et à définir des critères d'acceptation permettant de vérifier leur bon fonctionnement.

## 2. Développement du CRUD des objets

Je me suis chargée du développement des fonctionnalités de gestion des objets dans le backend de l'application.

L'objectif est de permettre à Dragan, marchand du donjon, de gérer son catalogue : ajouter des objets, modifier leurs informations et supprimer des objets qui ne sont plus proposés à la vente.

Le développement du CRUD est réalisé dans le backend Java avec Spring Boot. Les fonctionnalités sont accessibles via l'API REST `/api/objets` :
- `GET /api/objets` permet de consulter le catalogue.
- `GET /api/objets/{id}` permet de consulter un objet.
- `POST /api/objets` permet de créer un objet et renvoie le statut `201 Created`.
- `PUT /api/objets/{id}` permet de modifier un objet.
- `DELETE /api/objets/{id}` permet de supprimer un objet et renvoie le statut `204 No Content`.

L'organisation du code repose sur plusieurs couches :
- Entity : représentation des objets.
- Repository : accès aux données.
- Service : gestion de la logique métier.
- Controller : exposition des fonctionnalités via l'API REST.
- DTO : structuration des données échangées avec l'API.

L'entité `Objet` contient un identifiant, un nom, une description, un prix et une quantité en stock. Le DTO `ObjetDTO` porte les données échangées avec l'API et les règles de validation : le nom ne peut pas être vide (`@NotBlank`), le prix doit être présent et strictement positif (`@NotNull` et `@Positive`), et le stock doit être présent et positif ou nul (`@NotNull` et `@PositiveOrZero`). Le starter Spring Boot Validation a été ajouté au projet et les requêtes de création et de modification sont validées avec `@Valid`.

Lors d'une modification, le service recherche d'abord l'objet demandé, puis met à jour son nom, sa description, son prix et son stock. Si l'objet n'existe pas, les opérations de modification et de suppression renvoient une erreur `404 Not Found`. Le message d'erreur est exposé dans la réponse JSON par un gestionnaire global d'exceptions (`ApiExceptionHandler`).

## 3. Difficultés rencontrées et solutions apportées

Lors des tests, les erreurs `404` étaient bien produites pour un objet inexistant, mais leur message n'était pas présent dans le corps de la réponse HTTP. J'ai ajouté un gestionnaire global d'exceptions avec `@RestControllerAdvice` afin de renvoyer le message dans une réponse JSON, ce qui le rend exploitable par les clients de l'API.

## 4. Tests et validation

J'ai ajouté des tests d'intégration dans `ObjetControllerTests`, avec Spring Boot, MockMvc et la base H2. Ils vérifient :
- La création d'un objet valide et sa présence dans le catalogue, avec son stock.
- Le rejet d'une création lorsque le nom est vide, le prix absent ou non positif, ou le stock absent ou négatif.
- La modification des informations d'un objet et le rejet de valeurs invalides.
- Le retour d'une erreur `404` accompagnée d'un message lors de la modification ou de la suppression d'un objet inexistant.
- La suppression d'un objet et sa disparition du catalogue.

## 5. Mise en place de l'authentification

J'ai ajouté une couche d'authentification au backend avec Spring Security afin de réserver l'accès aux routes de l'API au marchand Dragan. Pour le périmètre actuel, l'utilisateur est déclaré en mémoire avec le rôle `MARCHAND`. Son mot de passe est fourni par une variable d'environnement et encodé avec BCrypt.

L'API utilise une authentification par session, adaptée à la future page de connexion du frontend. La configuration comprend :
- `GET /api/csrf`, qui fournit un jeton CSRF au client.
- `POST /api/login`, qui authentifie Dragan et ouvre une session.
- `POST /api/logout`, qui ferme la session.
- La restriction des routes `/api/**` au rôle `MARCHAND`.

J'ai créé la route temporaire `GET /api/test/protected` qui permet de vérifier les accès avant l'implémentation des CRUD Objet et Commande. Ceux-ci ne font pas encore partie de cette étape (PR correspondante en review) ; ils seront protégés par la même règle lorsqu'ils seront développés sous `/api/`.

Le fichier `.env` local contient le mot de passe de Dragan et est ignoré par Git. Un fichier `.env.example` indique les variables attendues sans contenir de secret. La procédure d'authentification destinée au futur frontend est décrite dans le README.

## 6. Tests et validation de l'authentification

J'ai ajouté des tests d'intégration avec Spring Boot et MockMvc. Ils vérifient :
- Le retour `401 Unauthorized` lorsqu'une route protégée est appelée sans authentification.
- Le retour `403 Forbidden` pour un utilisateur authentifié ne possédant pas le rôle `MARCHAND`.
- L'accès autorisé de Dragan après une connexion réussie.
- La récupération du jeton CSRF et le rejet d'une requête de connexion sans jeton.

Les tests ciblés de sécurité passent. Le front sera réalisé plus tard, dans une US ultérieure. 

## 7. Bilan personnel
A compléter à la fin du projet.
- Découverte de Github Project et de son utilisation pour le suivi du projet.
## 5. Bilan personnel
A compléter à la fin du projet. 
