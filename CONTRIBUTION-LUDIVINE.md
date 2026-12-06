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

- Lors des tests, les erreurs `404` étaient bien produites pour un objet inexistant, mais leur message n'était pas présent dans le corps de la réponse HTTP. J'ai ajouté un gestionnaire global d'exceptions avec `@RestControllerAdvice` afin de renvoyer le message dans une réponse JSON, ce qui le rend exploitable par les clients de l'API.

- J'ai complété `ApiExceptionHandler` pour renvoyer les erreurs de validation Bean Validation avec le nom du champ et la raison dans `{"message":"..."}`. Les corps JSON illisibles renvoient également une erreur `400` dans ce format, tandis que les erreurs métier `404` et `409` conservent leurs messages JSON. Des tests d'intégration vérifient le format et les détails de validation pour les objets et les commandes. L'affichage de ces messages à l'utilisateur reste à réaliser côté frontend.

## 4. Tests et validation

J'ai ajouté des tests d'intégration dans `ObjetControllerTests`, avec Spring Boot, MockMvc et la base H2. Ils vérifient :
- La création d'un objet valide et sa présence dans le catalogue, avec son stock.
- Le rejet d'une création lorsque le nom est vide, le prix absent ou non positif, ou le stock absent ou négatif.
- La modification des informations d'un objet et le rejet de valeurs invalides.
- Le retour d'une erreur `404` accompagnée d'un message lors de la modification ou de la suppression d'un objet inexistant.
- La suppression d'un objet et sa disparition du catalogue.

## 5. Mise en place de l'authentification

J'ai ajouté une couche d'authentification au backend avec Spring Security. Les comptes `dragan` (rôle `MARCHAND`) et `aventurier` (rôle `AVENTURIER`) sont déclarés en mémoire. Leurs mots de passe sont fournis respectivement par `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD`, puis encodés avec BCrypt.

Les droits sont répartis selon les rôles :
- Le marchand peut consulter, créer, modifier et supprimer les objets du catalogue. Il peut également consulter les commandes.
- L'aventurier peut consulter le catalogue et passer une commande, mais ne peut ni gérer le catalogue ni consulter les commandes.

L'API utilise une authentification par session, adaptée à l'interface web. La configuration comprend :
- `GET /api/csrf`, qui fournit un jeton CSRF au client.
- `POST /api/login`, qui authentifie l'utilisateur et ouvre une session.
- `POST /api/logout`, qui ferme la session.

La route `GET /api/test/protected` reste réservée au marchand afin de vérifier les accès spécifiques à ce rôle.

Les mots de passe sont définis localement dans `.env` (ignoré par Git) ou dans l'environnement. `.env.example` indique les variables attendues sans contenir de secret. La CI génère des mots de passe éphémères pour les tests. La procédure d'authentification est décrite dans le README.

Pour l'US aventurier, j'ai complété `SecurityConfig` avec des règles par méthode HTTP, ajouté les tests d'accès et documenté la configuration des deux comptes. Les règles distinguent notamment la consultation du catalogue, la création d'une commande et la consultation des commandes, cette dernière étant réservée au marchand.

## 6. Tests et validation de l'authentification

J'ai ajouté des tests d'intégration avec Spring Boot et MockMvc. Ils vérifient :
- Le retour `401 Unauthorized` lorsqu'une route protégée est appelée sans authentification.
- Le retour `403 Forbidden` pour un utilisateur authentifié ne possédant pas le rôle requis.
- La connexion et les accès autorisés de Dragan et de l'aventurier.
- L'accès de l'aventurier au catalogue et la possibilité de passer une commande.
- Le refus d'accès de l'aventurier aux opérations de gestion du catalogue et à la consultation des commandes.
- La récupération du jeton CSRF et le rejet d'une requête de connexion sans jeton.

Les tests ciblés de sécurité passent. Ils vérifient également que les fichiers statiques de l'interface sont accessibles sans authentification.

## 7. Développement de l'interface web

J'ai réalisé une première version de l'interface web statique afin de permettre l'utilisation de l'application depuis un navigateur, sans passer par un client HTTP comme Postman. Les fichiers HTML, CSS et JavaScript sont regroupés dans `front/` et ne nécessitent aucun outil de build. Le backend les inclut dans le classpath grâce à la configuration des ressources Maven et les sert sur la même origine que l'API.

La communication entre l'interface et le backend repose sur des requêtes HTTP effectuées avec l'API native `fetch`. Le module `api.js` centralise ces appels vers les routes `/api/` et transmet le cookie de session avec `credentials: "include"`. Pour les requêtes qui modifient des données, il ajoute également le jeton CSRF dans l'en-tête `X-CSRF-TOKEN`. Les identifiants de connexion sont envoyés au format formulaire ; les données du catalogue et les commandes sont échangées au format JSON.

La page de connexion envoie le nom d'utilisateur et le mot de passe à `POST /api/login` au format formulaire. Avant la connexion, l'interface récupère un jeton avec `GET /api/csrf` et l'envoie dans l'en-tête `X-CSRF-TOKEN`. Les requêtes utilisent `credentials: "include"` pour transmettre le cookie de session. Les erreurs d'identifiants sont affichées directement dans la page, sans rechargement. La déconnexion appelle `POST /api/logout`.

Après la connexion, le catalogue est récupéré depuis `GET /api/objets` et affiché avec le nom, la description, le prix et la quantité en stock. Les objets en rupture sont signalés clairement. L'interface traite aussi les réponses `401` et `403` afin d'inviter l'utilisateur à se reconnecter ou de lui indiquer qu'il ne dispose pas des droits nécessaires.

Pour l'aventurier, l'interface prévoit l'ajout d'objets à un panier et l'envoi d'une commande à `POST /api/commandes`, avec le jeton CSRF requis. La consultation des commandes reste réservée au marchand.

Le code JavaScript est réparti en modules ES : `api.js` centralise les appels réseau et la gestion du CSRF, `auth.js` gère la connexion et la déconnexion, `catalogue.js` s'occupe du catalogue et du panier, et `app.js` coordonne les écrans. La mise en page utilise des éléments HTML sémantiques, des classes CSS selon la convention BEM et des variables définies dans `:root`. Le style s'inspire d'une taverne de jeu de rôle, avec des teintes de bois sombre, des panneaux de parchemin et des accents dorés, tout en restant responsive. Cette proposition est un premier jet et pourra être améliorée ou modifiée par la suite, après avis de Mathéo sur le sujet.

## 8. Relecture de code et validation des Pull Requests

En complément de mes développements, j'ai participé à la relecture de plusieurs Pull Requests afin de comprendre les contributions de Mathéo, de vérifier leur cohérence avec les besoins du projet et de suivre leur intégration dans la branche principale.

### PR #12 : configuration CORS

J'ai examiné la configuration CORS du backend. Elle autorise l'origine du frontend définie dans la variable d'environnement `FRONT_ORIGIN`, avec `http://localhost:5500` comme valeur par défaut. J'ai vérifié les méthodes HTTP autorisées (`GET`, `POST`, `PUT`, `DELETE`), les en-têtes nécessaires aux échanges (`Content-Type` et `X-CSRF-TOKEN`) ainsi que l'autorisation des cookies de session avec `allowCredentials`.

La configuration s'applique aux routes `/api/**`. J'ai également étudié les tests associés, qui vérifient qu'une origine autorisée peut effectuer une requête préliminaire, qu'une origine non autorisée est refusée et que les échanges avec authentification par session sont bien pris en compte. Les tests distinguent aussi les erreurs liées à l'authentification (`401`) et à la protection CSRF (`403`) du mécanisme CORS.

### PR #27 : gestion des commandes

J'ai relu la PR #27 portant sur les commandes, réalisée par Mathéo. J'ai vérifié les critères des User Stories, les règles d'accès et les cas d'erreur, puis partagé mes remarques. Malgré quelques points à reconsidérer, j'ai approuvé la PR et l'ai intégrée dans la branche principale.

### PR #40 : consultation du catalogue et détail d'un objet

J'ai examiné la PR #40, qui ajoute la consultation du catalogue et l'affichage du détail d'un objet côté frontend.

J'ai étudié les appels à l'API, la récupération des données et la gestion des erreurs HTTP, notamment les réponses `401` et `403`. J'ai également vérifié la manière dont les informations sont injectées dans le DOM, avec l'utilisation de `textContent` pour afficher les données sans les interpréter comme du HTML.

J'ai regardé la gestion de l'affichage du détail, notamment la création des boutons associés aux objets et la mise en avant du titre lors de l'ouverture du détail. J'ai aussi examiné les tests backend associés à la consultation du catalogue, à l'affichage d'un objet existant, au cas d'un objet inexistant et aux droits de l'aventurier.

Après cette relecture, j'ai approuvé et fusionné la PR.

### PR #43 : tests unitaires des services

J'ai également examiné la PR #43, consacrée aux tests unitaires de `ObjetService` et `CommandeService`.

J'ai étudié les cas couverts pour la gestion des objets : consultation du catalogue, recherche d'un objet, création, modification et suppression, y compris les situations où l'objet n'existe pas ou lorsque les données ne sont pas valides.

Pour les commandes, j'ai vérifié les tests portant sur la création d'une commande, la diminution du stock, la conservation du prix au moment de l'achat, ainsi que les cas de stock insuffisant ou d'objet inexistant.

J'ai également regardé l'utilisation de JUnit 5 et Mockito, notamment les annotations `@Mock` et `@InjectMocks`, ainsi que les vérifications des interactions avec les repositories. Cette PR m'a permis d'étudier la différence entre les tests unitaires d'un service, qui isolent sa logique métier, et les tests d'intégration qui vérifient plusieurs composants ensemble.

Après cette relecture, j'ai approuvé et fusionné la PR.

## 9. Bilan personnel

Ce projet m'a permis de mettre en pratique plusieurs notions abordées en cours, notamment :
- La création et l'utilisation de GitHub Projects pour organiser le travail et suivre l'avancement des User Stories.
- La structuration d'une application backend avec Spring Boot, en séparant les entités, repositories, services, contrôleurs et DTO.
- La configuration de Spring Security, des rôles, des sessions et de la protection CSRF.
- La distinction entre CORS, authentification et autorisation.
- La rédaction de tests unitaires avec JUnit 5 et Mockito, ainsi que de tests d'intégration avec Spring Boot et MockMvc.
- La relecture de code et l'analyse de contributions réalisées par un autre membre de l'équipe.
- L'utilisation des conventions de nommage et des Conventional Commits pour faciliter la lecture de l'historique du projet.