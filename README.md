# Le Donjon du Marchand

[![CI](https://github.com/LudivineLeLan/donjon-marchand/actions/workflows/ci.yml/badge.svg)](https://github.com/LudivineLeLan/donjon-marchand/actions/workflows/ci.yml)

Application de gestion du comptoir de Dragan, marchand du donjon : catalogue d'objets, commandes des aventuriers et interface web. Le nom de l'application est **Le Donjon du Marchand**.

Stack : Java 25, Spring Boot 4, Spring Security (session et CSRF), Spring Data JPA, base H2, Maven, interface HTML / CSS / JavaScript sans outil de build.

## Prérequis
- Java 25, ou Docker.
- Un fichier `.env` à la racine, créé à partir de `.env.example`, dans lequel on remplace les valeurs d'exemple. Ce fichier est ignoré par Git.

## Installation
`git clone <URL_DU_DEPOT>` puis `cd donjon-marchand`.

## Lancement local
Depuis `back` :
- Windows : `.\mvnw.cmd spring-boot:run`
- Linux / macOS : `./mvnw spring-boot:run`

Au premier démarrage, un catalogue de démonstration est créé automatiquement s'il est vide. La base H2 est enregistrée dans `back/data/` et les objets restent disponibles après un redémarrage.

Application : [http://localhost:9003](http://localhost:9003)

## Lancement Docker (depuis la racine)
L'image utilise le jar construit par Maven : il faut donc le construire avant l'image.

Windows (PowerShell) :
```
cd back; .\mvnw.cmd package -DskipTests; cd ..
docker build -f .\back\Dockerfile -t donjon-marchand .\back
docker run --rm --name donjon-marchand --env-file .env -p 9003:9003 -v donjon-marchand-data:/app/data donjon-marchand
```

Linux / macOS :
```
(cd back && ./mvnw package -DskipTests)
docker build -f back/Dockerfile -t donjon-marchand back
docker run --rm --name donjon-marchand --env-file .env -p 9003:9003 -v donjon-marchand-data:/app/data donjon-marchand
```

`MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD` doivent être définis dans le fichier `.env`, que `--env-file` transmet au conteneur. Le volume Docker conserve la base lors du remplacement du conteneur.

Une fois le conteneur lancé, il apparaît dans Docker Desktop avec le port 9003 publié :

![Conteneur donjon-marchand en cours d'exécution dans Docker Desktop](images/running-docker.png)

L'application est alors accessible sur [http://localhost:9003](http://localhost:9003), avec sa page de connexion :

![Page de connexion de l'application lancée avec Docker](images/connexion-docker.png)

## Comptes
Les comptes `dragan` (rôle marchand) et `aventurier` (rôle aventurier) utilisent respectivement `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD`, définis dans `.env` ou dans l'environnement. Le marchand peut gérer le catalogue et consulter les commandes ; l'aventurier peut consulter le catalogue et passer une commande.

## Interface web
L'interface web statique est servie par l'application sur [http://localhost:9003](http://localhost:9003). Les fichiers HTML, CSS et JavaScript sont dans `front/` et sont inclus dans le classpath par Maven. Après connexion, Dragan dispose d'un menu pour consulter le comptoir, ajouter/modifier/supprimer des objets et consulter les commandes avec leur détail. L'aventurier peut consulter le catalogue et passer une commande.

## Endpoints de l'API

| Méthode | Route | Accès | Description |
|---|---|---|---|
| `GET` | `/api/csrf` | public | Fournit un jeton CSRF |
| `POST` | `/api/login` | public | Connexion (formulaire `username` / `password`) |
| `POST` | `/api/logout` | public | Déconnexion |
| `GET` | `/api/objets` | marchand, aventurier | Consulter le catalogue |
| `GET` | `/api/objets/{id}` | marchand, aventurier | Consulter un objet |
| `POST` | `/api/objets` | marchand | Ajouter un objet |
| `PUT` | `/api/objets/{id}` | marchand | Modifier un objet |
| `DELETE` | `/api/objets/{id}` | marchand | Supprimer un objet |
| `POST` | `/api/commandes` | marchand, aventurier | Passer une commande |
| `GET` | `/api/commandes` | marchand | Consulter les commandes |
| `GET` | `/api/commandes/{id}` | marchand | Consulter une commande |
| `GET` | `/api/test/protected` | marchand | Route de test protégée |

Les erreurs sont renvoyées en JSON sous la forme `{"message": "..."}` : `400` (requête invalide), `401` (non connecté), `403` (droits insuffisants ou jeton CSRF absent), `404` (introuvable), `409` (stock insuffisant).

## Authentification de l'API

L'API utilise une session et HTTP Basic n'est pas activé. Le frontend :

1. Appeler `GET /api/csrf` et conserver le jeton renvoyé dans le corps de la réponse.
2. Envoyer `POST /api/login` avec `username` et `password` en formulaire (`application/x-www-form-urlencoded`), le cookie de session et le jeton CSRF dans l'en-tête `X-CSRF-TOKEN`. Une connexion réussie renvoie `204`.
3. Envoyer le cookie de session et le jeton CSRF sur les requêtes modifiant des données. Après connexion ou déconnexion, appeler de nouveau `/api/csrf` pour obtenir un jeton CSRF valide.
4. Appeler `POST /api/logout` avec le cookie de session et un jeton CSRF pour se déconnecter.

Le navigateur inclut le cookie de session dans les requêtes (`credentials: "include"` avec `fetch`). L'interface est servie par le backend sur la même origine.

## Tests et couverture
Depuis `back` :
- Windows : `.\mvnw.cmd verify`
- Linux / macOS : `./mvnw verify`

Cette commande lance les tests unitaires (JUnit et Mockito) et les tests d'intégration (MockMvc, base H2 en mémoire), puis génère le rapport de couverture JaCoCo dans `back/target/site/jacoco/index.html`. Les tests lisent `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD` dans l'environnement.

La CI GitHub Actions lance les mêmes tests sur chaque pull request, publie le rapport de couverture et vérifie la construction de l'image Docker. Dependabot propose chaque semaine des pull requests de mise à jour des dépendances.