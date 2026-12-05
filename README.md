# Donjon Marchand

Prérequis : Java 25 ou Docker.

## Installation
`git clone <URL_DU_DEPOT>` puis `cd donjon-marchand`.

## Lancement local
Créer `.env` à la racine à partir de `.env.example`, puis remplacer les valeurs d’exemple. Ce fichier est ignoré par Git. Depuis `back`, lancer `.\mvnw.cmd spring-boot:run`.

## Lancement Docker (depuis la racine)
Définir `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD` dans l’environnement, puis lancer `docker build -f .\back\Dockerfile -t donjon-marchand .\back` et `docker run --rm -e MARCHAND_PASSWORD -e AVENTURIER_PASSWORD -p 9003:9003 donjon-marchand`.

Application : [http://localhost:9003](http://localhost:9003)

Les comptes `dragan` (rôle marchand) et `aventurier` (rôle aventurier) utilisent respectivement `MARCHAND_PASSWORD` et `AVENTURIER_PASSWORD`, définis dans `.env` ou dans l’environnement. Le marchand peut gérer le catalogue et consulter les commandes ; l’aventurier peut consulter le catalogue et passer une commande.

Route de test protégée par le rôle marchand : `GET /api/test/protected`.

## Authentification de l'API

L'API utilise une session et HTTP Basic n'est pas activé. Le futur frontend devra :

1. Appeler `GET /api/csrf` et conserver le jeton renvoyé dans le corps de la réponse.
2. Envoyer `POST /api/login` avec `username` et `password` en formulaire (`application/x-www-form-urlencoded`), le cookie de session et le jeton CSRF dans l'en-tête `X-CSRF-TOKEN`. Une connexion réussie renvoie `204`.
3. Envoyer le cookie de session et le jeton CSRF sur les requêtes modifiant des données. Après connexion ou déconnexion, appeler de nouveau `/api/csrf` pour obtenir un jeton CSRF valide.
4. Appeler `POST /api/logout` avec le cookie de session et un jeton CSRF pour se déconnecter.

Le navigateur doit inclure le cookie de session dans les requêtes (`credentials: "include"` avec `fetch`). La configuration CORS sera à ajouter si le frontend est servi sur une origine différente.
