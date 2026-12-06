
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

### Persistance et catalogue de démonstration

La base H2 est configurée en mode fichier (`back/data/donjon-marchand`) afin que les objets créés ou modifiés restent disponibles après l'arrêt et le redémarrage de l'application. H2 a été conservée car elle est légère et ne demande pas l'installation ni l'administration d'un serveur de base de données, ce qui convient au périmètre d'un petit projet et simplifie son lancement local.

Au premier démarrage, un initialiseur ajoute sept objets de démonstration uniquement si le catalogue est vide. Cela permet d'essayer immédiatement l'affichage du catalogue et les commandes, sans recréer les données ni écraser les changements lors des redémarrages suivants. Les tests utilisent une base H2 en mémoire isolée pour ne pas modifier la base persistante locale. En Docker, un volume nommé monté sur `/app/data` conserve les données lors du remplacement du conteneur.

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

L'API utilise une authentification par session, adaptée à l'interface web. La configuration comprend :
- `GET /api/csrf`, qui fournit un jeton CSRF au client.
- `POST /api/login`, qui authentifie Dragan et ouvre une session.
- `POST /api/logout`, qui ferme la session.
- La restriction des routes `/api/**` au rôle `MARCHAND`.

La route `GET /api/test/protected` permet de vérifier qu'un utilisateur authentifié avec le rôle marchand peut accéder à une route protégée.

Le fichier `.env` local contient le mot de passe de Dragan et est ignoré par Git. Un fichier `.env.example` indique les variables attendues sans contenir de secret. Le contrat d'authentification utilisé par l'interface web est décrit dans le README.

## 6. Tests et validation de l'authentification

J'ai ajouté des tests d'intégration avec Spring Boot et MockMvc. Ils vérifient :
- Le retour `401 Unauthorized` lorsqu'une route protégée est appelée sans authentification.
- Le retour `403 Forbidden` pour un utilisateur authentifié ne possédant pas le rôle `MARCHAND`.
- L'accès autorisé de Dragan après une connexion réussie.
- La récupération du jeton CSRF et le rejet d'une requête de connexion sans jeton.

Les tests ciblés de sécurité passent. Ils vérifient également que les fichiers statiques de l'interface sont accessibles sans authentification.

## 7. Développement de l'interface web

J'ai réalisé une première version de l'interface web statique afin de permettre l'utilisation de l'application depuis un navigateur, sans passer par un client HTTP comme Postman. Les fichiers HTML, CSS et JavaScript sont regroupés dans `front/` et ne nécessitent aucun outil de build. Le backend les inclut dans le classpath grâce à la configuration des ressources Maven et les sert sur la même origine que l'API.

La communication entre l'interface et le backend repose sur des requêtes HTTP effectuées avec l'API native `fetch`. Le module `api.js` centralise ces appels vers les routes `/api/` et transmet le cookie de session avec `credentials: "include"`. Pour les requêtes qui modifient des données, il ajoute également le jeton CSRF dans l'en-tête `X-CSRF-TOKEN`. Les identifiants de connexion sont envoyés au format formulaire ; les données du catalogue et les commandes sont échangées au format JSON.

La page de connexion envoie le nom d'utilisateur et le mot de passe à `POST /api/login` au format formulaire. Avant la connexion, l'interface récupère un jeton avec `GET /api/csrf` et l'envoie dans l'en-tête `X-CSRF-TOKEN`. Les requêtes utilisent `credentials: "include"` pour transmettre le cookie de session. Les erreurs d'identifiants sont affichées directement dans la page, sans rechargement. La déconnexion appelle `POST /api/logout`.

Après la connexion, le catalogue est récupéré depuis `GET /api/objets` et affiché avec le nom, la description, le prix et la quantité en stock. Les objets en rupture sont signalés clairement. L'interface traite aussi les réponses `401` et `403` afin d'inviter l'utilisateur à se reconnecter ou de lui indiquer qu'il ne dispose pas des droits nécessaires.

Pour l'aventurier, l'interface prévoit l'ajout d'objets à un panier et l'envoi d'une commande à `POST /api/commandes`, avec le jeton CSRF requis. Cette partie dépend de la disponibilité du rôle `AVENTURIER` dans la branche backend utilisée.

Le code JavaScript est réparti en modules ES : `api.js` centralise les appels réseau et la gestion du CSRF, `auth.js` gère la connexion et la déconnexion, `catalogue.js` s'occupe du catalogue et du panier, et `app.js` coordonne les écrans. La mise en page utilise des éléments HTML sémantiques, des classes CSS selon la convention BEM et des variables définies dans `:root`. Le style s'inspire d'une taverne de jeu de rôle, avec des teintes de bois sombre, des panneaux de parchemin et des accents dorés, tout en restant responsive. Cette proposition est un premier jet et pourra être améliorée ou modifiée par la suite, après avis de Mathéo sur le sujet.

## 8. Bilan personnel
A compléter à la fin du projet.
- Découverte de Github Project et de son utilisation pour le suivi du projet.
