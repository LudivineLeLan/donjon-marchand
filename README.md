# Donjon Marchand

Prérequis : Java 25 ou Docker.

## Installation
`git clone <URL_DU_DEPOT>` puis `cd donjon-marchand`.

## Lancement local
`cd back` puis `.\mvnw.cmd spring-boot:run`

## Lancement Docker (depuis la racine)
`docker build -f .\back\Dockerfile -t donjon-marchand .\back` puis `docker run --rm -p 9003:9003 donjon-marchand`

Application : [http://localhost:9003](http://localhost:9003)

test
