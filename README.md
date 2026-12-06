# Donjon Marchand

Prérequis : Java 25 ou Docker.

## Installation
`git clone <URL_DU_DEPOT>` puis `cd donjon-marchand`.

## Lancement local
Créer `.env` à la racine à partir de `.env.example`, puis remplacer les valeurs d’exemple. Ce fichier est ignoré par Git. Depuis `back`, lancer `.\mvnw.cmd spring-boot:run`. Au premier démarrage, un catalogue de démonstration est créé automatiquement s'il est vide. La base H2 est enregistrée dans `back/data/` et les objets restent disponibles après un redémarrage.

## Lancement Docker (depuis la racine)
Définir `MARCHAND_PASSWORD` dans l’environnement, puis lancer `docker build -f .\back\Dockerfile -t donjon-marchand .\back` et `docker run --rm -e MARCHAND_PASSWORD -p 9003:9003 -v donjon-marchand-data:/app/data donjon-marchand`. Le volume Docker conserve la base lors du remplacement du conteneur.

Application : [http://localhost:9003](http://localhost:9003)

Route protégée : `GET /api/test/protected`, avec l’utilisateur `dragan` et le mot de passe défini dans `.env`.

L'interface web statique est servie par l'application sur [http://localhost:9003](http://localhost:9003). Les fichiers HTML, CSS et JavaScript sont dans `front/` et sont inclus dans le classpath par Maven. L'interface permet à Dragan de consulter le catalogue ; l'espace aventurier et la prise de commande nécessitent la branche backend qui inclut le rôle aventurier.

## Authentification de l'API

L'API utilise une session et HTTP Basic n'est pas activé. Le frontend :

1. Appeler `GET /api/csrf` et conserver le jeton renvoyé dans le corps de la réponse.
2. Envoyer `POST /api/login` avec `username` et `password` en formulaire (`application/x-www-form-urlencoded`), le cookie de session et le jeton CSRF dans l'en-tête `X-CSRF-TOKEN`. Une connexion réussie renvoie `204`.
3. Envoyer le cookie de session et le jeton CSRF sur les requêtes modifiant des données. Après connexion ou déconnexion, appeler de nouveau `/api/csrf` pour obtenir un jeton CSRF valide.
4. Appeler `POST /api/logout` avec le cookie de session et un jeton CSRF pour se déconnecter.

Le navigateur inclut le cookie de session dans les requêtes (`credentials: "include"` avec `fetch`). L'interface est servie par le backend sur la même origine.
