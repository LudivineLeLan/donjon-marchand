# Note de contribution personnelle

## 1. Organisation et cadrage du projet

Au démarrage du projet, j'ai pris en charge la création et la configuration du GitHub Project afin de disposer d'un espace commun pour organiser le travail en binôme avec Mathéo.

J'ai choisi de m'appuyer sur les GitHub Issues pour formaliser les User Stories, et sur les Pull Requests pour suivre les modifications proposées dans le code. L'objectif était de centraliser les informations, de visualiser l'avancement des tâches et de faciliter leur répartition entre nous.

Avec Mathéo, nous avons défini des User Stories d'après le cahier des charges proposé. Nous avons identifié les fonctionnalités attendues, formalisé les besoins sous forme de scénarios utilisateurs et défini des critères d'acceptation. Cette étape nous a permis de mieux délimiter le périmètre fonctionnel et de disposer de critères concrets pour commencer à travailler.

## 2. Développement du backend : gestion du catalogue

J'ai pris en charge le développement du CRUD des objets dans le backend Java avec Spring Boot.

Mon objectif était de permettre à Dragan, le marchand du donjon, de gérer son catalogue de manière autonome : créer de nouveaux objets, modifier leurs caractéristiques et supprimer ceux qui ne sont plus proposés à la vente.

Pour cette partie, j'ai conservé l'organisation en couches proposée par Spring Boot, avec une séparation entre les entités, les repositories, les services et les controllers. J'ai également introduit un DTO (`ObjetDTO`) pour distinguer les données échangées avec l'API de leur représentation en base de données, et éviter de rendre directement l'entité accessible depuis l'API.

J'ai défini les propriétés attendues pour un objet : un nom, une description, un prix et une quantité en stock. J'ai ensuite mis en place des contraintes de validation avec Bean Validation. Le nom ne peut pas être vide, le prix doit être positif et le stock doit être positif ou nul.

J'ai choisi de réaliser ces contrôles côté backend pour garantir la cohérence des données, quel que soit le client qui utilise l'API.

J'ai également traité les cas où un objet demandé n'existe pas : les opérations de modification et de suppression renvoient ainsi une réponse `404 Not Found` plutôt que de laisser l'erreur se produire sans traitement explicite.

### Persistance des données

Pour la base de données, j'ai retenu H2, configurée en mode fichier.

Ce choix répondait au périmètre du projet : nous avions besoin d'une base relationnelle simple à mettre en place, sans imposer l'installation et l'administration d'un serveur de base de données. Le mode fichier permet aussi de conserver les modifications entre deux démarrages de l'application.

J'ai également mis en place un initialiseur qui ajoute sept objets de démonstration uniquement lorsque le catalogue est vide. Ainsi, l'application est immédiatement exploitable lors de son premier lancement, sans pour autant réinitialiser les données à chaque redémarrage.

Enfin, j'ai isolé la base utilisée par les tests en configurant H2 en mémoire. Cela évite que les opérations réalisées pendant les tests viennent modifier les données locales du projet. Pour l'exécution avec Docker, un volume nommé permet de conserver les données lors du remplacement du conteneur.

## 3. Gestion des erreurs et fiabilisation de l'API

Au cours du développement et des premiers tests, j'ai rencontré un problème concernant le traitement des erreurs HTTP.

Les réponses `404` étaient correctement renvoyées lorsqu'un objet n'existait pas, mais le message associé n'était pas présent dans le corps de la réponse. J'ai donc ajouté un gestionnaire global d'exceptions avec `@RestControllerAdvice`, afin de centraliser le traitement des erreurs et de fournir des réponses JSON exploitables par les clients de l'API.

J'ai ensuite appliqué ce même traitement aux erreurs de validation Bean Validation. J'ai choisi de faire apparaître le nom du champ concerné et la raison du rejet dans le message retourné. Les corps JSON illisibles sont également traités avec une réponse `400 Bad Request`.

Cette évolution permet d'harmoniser les réponses d'erreur et de faciliter leur exploitation par le frontend. J'ai accompagné ces modifications de tests d'intégration pour vérifier les codes HTTP et le contenu des réponses.

## 4. Mise en place de l'authentification et gestion des rôles

Une fois les premières fonctionnalités du backend développées, j'ai travaillé sur la sécurisation de l'API avec Spring Security.

Dans un premier temps, j'ai mis en place un compte marchand, Dragan, associé au rôle `MARCHAND`. L'objectif était de réserver les opérations de gestion du catalogue à un utilisateur authentifié.

J'ai retenu une authentification par session plutôt qu'un système de jetons autonomes. Cette approche me semblait adaptée à notre application, qui prévoit une interface web communiquant avec le backend sur la même origine. Elle permet notamment de s'appuyer sur le cookie de session pour maintenir l'authentification entre les différentes requêtes.

J'ai également intégré la protection CSRF. Le frontend doit récupérer un jeton auprès du backend et le transmettre dans l'en-tête `X-CSRF-TOKEN`, lors des requêtes qui modifient des données. Ce mécanisme complète la gestion de session en protégeant les opérations sensibles.

Les identifiants ne sont pas directement inscrits dans le code source. J'ai choisi de les fournir par des variables d'environnement et d'utiliser BCrypt pour encoder les mots de passe. Le fichier `.env` reste local et est ignoré par Git, tandis que `.env.example` permet d'identifier les variables nécessaires à la configuration sans exposer de secrets.

### Évolution de la gestion des rôles

Avec l'évolution du périmètre fonctionnel, j'ai ensuite étendu cette configuration pour intégrer un second profil : l'aventurier (`AVENTURIER`).

Cette évolution nécessitait de ne plus protéger l'ensemble de l'API derrière le rôle marchand, mais de distinguer les autorisations selon le profil et la nature de l'opération.

J'ai donc adapté le fichier `SecurityConfig` pour définir les droits associés aux différentes méthodes HTTP et aux ressources concernées :

- Le marchand peut gérer le catalogue et consulter les commandes.
- L'aventurier peut consulter le catalogue et passer une commande, mais ne peut pas modifier les objets ni consulter les commandes.

J'ai choisi de définir ces restrictions au niveau du backend afin que les droits ne reposent pas uniquement sur les possibilités affichées dans l'interface. Même si une fonctionnalité n'est pas accessible depuis le frontend, l'API doit rester protégée contre les requêtes directes.

Les deux comptes sont déclarés en mémoire : leurs mots de passe sont fournis respectivement par `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD`.

## 5. Tests d'intégration et vérification des fonctionnalités

J'ai accompagné le développement du backend par la mise en place de tests d'intégration avec Spring Boot et MockMvc.

Pour le CRUD des objets, j'ai vérifié :
- La création d'un objet valide et sa présence dans le catalogue.
- Le rejet des données invalides : un nom vide, un prix absent ou négatif et un stock négatif.
- La modification des caractéristiques d'un objet.
- Le traitement des erreurs lorsqu'un objet inexistant est demandé.
- La suppression d'un objet et sa disparition du catalogue.

J'ai également développé des tests spécifiques à la sécurité afin de vérifier les différents niveaux d'accès.

Ces tests couvrent :
- Le refus d'accès (`401 Unauthorized`) lorsqu'un utilisateur n'est pas authentifié.
- Le refus d'accès (`403 Forbidden`) lorsqu'un utilisateur authentifié ne possède pas les autorisations nécessaires.
- La connexion et l'accès aux ressources pour les deux profils.
- Les restrictions propres au rôle aventurier, notamment l'impossibilité de gérer le catalogue ou de consulter les commandes.
- La récupération du jeton CSRF et le rejet d'une requête de connexion lorsque celui-ci est absent.

J'ai choisi de tester ces différents scénarios plutôt que de vérifier uniquement les cas de fonctionnement nominal, car les règles d'accès et les validations constituent une partie importante du comportement attendu de l'application.

Les tests du backend permettent ainsi de vérifier que les fonctionnalités et les restrictions restent cohérentes malgré les évolutions du projet.

## 6. Relecture et intégration des contributions

Dans le cadre du travail en binôme, j'ai également participé à la relecture du code développé par Mathéo. Ces reviews m'ont permis d'examiner différentes parties du projet, de comprendre les choix d'implémentation et de vérifier leur cohérence avec les besoins définis.

### PR #12 : configuration CORS

J'ai examiné la PR #12 portant sur la configuration CORS du backend.

J'ai vérifié que l'origine autorisée correspondait à celle du frontend, définie par la variable d'environnement `FRONT_ORIGIN`, avec `http://localhost:5500` comme valeur par défaut. J'ai également étudié les méthodes HTTP autorisées (`GET`, `POST`, `PUT`, `DELETE`), les en-têtes nécessaires aux échanges (`Content-Type` et `X-CSRF-TOKEN`) et l'autorisation des cookies de session avec `allowCredentials`.

La configuration s'applique aux routes `/api/**`. J'ai aussi examiné les tests associés, qui vérifient qu'une origine autorisée peut effectuer une requête préliminaire, qu'une origine non autorisée est refusée et que les échanges avec authentification par session sont bien pris en compte.

Cette review m'a notamment permis de distinguer les problèmes liés à CORS des refus liés à l'authentification (`401`) et à la protection CSRF (`403`).

### PR #27 : gestion des commandes

J'ai effectué la review de la PR #27 concernant les commandes. J'ai vérifié la prise en compte des critères des User Stories, les règles d'accès et le traitement des cas d'erreur.

J'ai partagé mes remarques sur les points qui me semblaient devoir être reconsidérés. Après cette vérification, j'ai validé la Pull Request afin de permettre son intégration dans la branche principale.

Cette étape m'a permis de prendre du recul sur le code produit par un autre membre de l'équipe et de vérifier la cohérence de son implémentation avec les besoins définis collectivement.

### PR #40 : consultation du catalogue et détail d'un objet

J'ai examiné la PR #40, qui ajoute la consultation du catalogue et l'affichage du détail d'un objet côté frontend.

J'ai étudié les appels à l'API, la récupération des données et la gestion des erreurs HTTP, notamment les réponses `401` et `403`. J'ai également vérifié la manière dont les informations sont injectées dans le DOM, avec l'utilisation de `textContent` pour afficher les données sans les interpréter comme du HTML.

J'ai aussi examiné la gestion de l'affichage du détail d'un objet et les tests backend associés à la consultation du catalogue, à l'affichage d'un objet existant, au cas d'un objet inexistant et aux droits de l'aventurier.

À l'issue de cette relecture, j'ai approuvé et fusionné la PR.

### PR #43 : tests unitaires des services

J'ai examiné la PR #43, consacrée aux tests unitaires de `ObjetService` et `CommandeService`.

J'ai étudié les cas couverts pour la gestion des objets : consultation du catalogue, recherche d'un objet, création, modification et suppression, y compris les situations où l'objet n'existe pas ou lorsque les données ne sont pas valides.

Pour les commandes, j'ai vérifié les tests portant sur la création d'une commande, la diminution du stock, la conservation du prix au moment de l'achat, ainsi que les cas de stock insuffisant ou d'objet inexistant.

J'ai également regardé l'utilisation de JUnit 5 et Mockito, notamment les annotations `@Mock` et `@InjectMocks`, ainsi que les vérifications des interactions avec les repositories. Cette review m'a permis d'approfondir la distinction entre les tests unitaires d'un service, qui isolent sa logique métier, et les tests d'intégration qui vérifient plusieurs composants ensemble.

À l'issue de cette relecture, j'ai approuvé et fusionné la PR.

## 7. Développement d'une première interface web

Après avoir travaillé sur les fonctionnalités et la sécurisation du backend, j'ai réalisé une première version de l'interface web afin de rendre l'application utilisable depuis un navigateur, sans avoir à passer par un outil comme Postman.

J'ai choisi de partir sur une interface statique en HTML, CSS et JavaScript natif, sans framework ni outil de build. Ce choix permet de limiter les dépendances et de conserver une mise en place simple, cohérente avec l'architecture actuelle du projet.

Les fichiers sont regroupés dans le dossier `front/` et servis directement par Spring Boot. Le frontend et le backend partagent ainsi la même origine, ce qui simplifie la gestion des cookies de session et des requêtes authentifiées.

Pour organiser le JavaScript, j'ai séparé les responsabilités en plusieurs modules :
- `api.js` centralise les appels HTTP et la gestion du jeton CSRF.
- `auth.js` gère les opérations de connexion et de déconnexion.
- `catalogue.js` prend en charge l'affichage du catalogue et le panier.
- `app.js` coordonne les différents écrans.

J'ai retenu l'API native `fetch` pour communiquer avec le backend, sans ajouter de dépendance externe pour les requêtes HTTP. Le module dédié aux appels API permet de centraliser la transmission du cookie de session et du jeton CSRF, plutôt que de répéter cette logique dans chaque fonctionnalité.

L'interface prévoit une page de connexion, l'affichage du catalogue et la gestion d'un panier pour l'aventurier. J'ai également pris en compte les réponses d'erreur du backend afin de pouvoir informer l'utilisateur en cas d'identifiants incorrects, de session expirée ou de droits insuffisants.

Pour l'aspect visuel, j'ai proposé une direction graphique inspirée d'une taverne de jeu de rôle, avec des teintes de bois sombre, des panneaux de parchemin et des accents dorés. J'ai utilisé des éléments HTML sémantiques, une organisation CSS basée sur la convention BEM et des variables centralisées pour faciliter les évolutions de la mise en page.

Il s'agit d'une première proposition. Elle sera probablement amenée à évoluer en fonction des retours de Mathéo et des besoins identifiés lors de l'intégration des fonctionnalités.

## 8. Bilan personnel

Ce projet m'a notamment permis de mettre en pratique :
- La découverte et l'utilisation de GitHub Projects pour organiser le travail et suivre l'avancement d'un projet en équipe.
- La structuration d'une application backend avec Java et Spring Boot.
- L'utilisation de Spring Security pour gérer l'authentification, les sessions et les autorisations selon les rôles.
- La rédaction de tests d'intégration avec Spring Boot et MockMvc.
- La découverte des tests unitaires avec JUnit 5 et Mockito à travers la relecture d'une contribution.
- La distinction entre CORS, authentification et protection CSRF.
- La pratique des revues de code et des Pull Requests dans le cadre d'un travail en binôme.
- L'application des conventions de nommage et de structuration du code, ainsi que des Conventional Commits pour assurer la lisibilité de l'historique Git.