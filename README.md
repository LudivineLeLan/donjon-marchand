# Donjon Marchand

Prérequis : Java 21 minimum, Maven ou Docker.

## Installation
`git clone <URL_DU_DEPOT>` puis `cd donjon-marchand`.

## Lancement local
`cd back` puis `.\mvnw.cmd spring-boot:run`

## Lancement Docker (depuis la racine)
`docker build -f .\back\Dockerfile -t donjon-marchand .\back` puis `docker run --rm -p 9003:9003 donjon-marchand`

Application disponible sur : [http://localhost:8080](http://localhost:8080) (port modifié pour la démo de conflit)