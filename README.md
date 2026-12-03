# Quizmaster

## Info

Application that allows learning and testing by completing ‘quizzes’, e.g. related to learning Java programming or any other topic. 
Currently, there are sample quizzes available related to learning Java, there is no possibility or need to log in to the service.

### Working app

https://quizmaster.tigerstel.xyz

### Technologies
- The ‘backend’ part of the application was written in Java using the Spring Framework;
- The ‘frontend’ was created using the Angular framework (also using Bootstrap in view) - frontend app is located in 'src/app/resources/frontend/quizmaster' folder;
- It uses the MongoDB non-relational database and the Liquibase tool for migration;
- When writing tests, apart form Java and JUnit, the Groovy language and the Spock and RestAssured libraries were used;

## Env variables

Create .env file in the root directory of the project and add the following properties:

- MONGO_USER=
- MONGO_PASS=
- MAIL_HOST=smtp.gmail.com
- MAIL_PORT=587
- MAIL_USERNAME=
- MAIL_PASSWORD=
- PLATFORM_SECRET= (optional; at least 32 characters, e.g. `openssl rand -base64 48`; empty keeps `/api/platform/**` closed)
- CORS_ALLOWED_ORIGINS= (comma separated frontend origins; the `dev` profile defaults to `http://localhost:4200`)

On Dokploy and `prod`, set `CORS_ALLOWED_ORIGINS` to the public frontend URL, e.g. `https://quizmaster.tigerstel.xyz`.
Browsers send an `Origin` header with every POST. Behind the proxy, the backend sees `http` on port 80 and not the
public `https` origin, so it treats these requests as cross-origin. If the origin is not in the list, the backend
rejects them with 403.

## MongoDB (single-node replica set)

MongoDB runs as a single-node replica set so that multi-document transactions work (ADR-0007).
The image is built from `docker/mongo`:

- `mongo:8.2` with `--replSet rs0` and an internal keyfile, which is required when a replica set uses authentication. The keyfile is generated inside the container on first start.
- The root user comes from `MONGO_INITDB_ROOT_USERNAME` / `MONGO_INITDB_ROOT_PASSWORD`, as with the plain image.
- The container healthcheck initiates the replica set when needed, idempotently, and reports `healthy` only once the member is `PRIMARY`.
- `MONGO_REPLICA_HOST` is the `host:port` the member advertises. Clients that connect with `replicaSet=rs0` must be able to resolve it. The default is `localhost:27017`.

### Run locally

The `dev` profile connects to `localhost:27017` with the root credentials `MONGO_USER` / `MONGO_PASS` from `.env`, using `authSource=admin&directConnection=true`.

```bash
docker build -t quizmaster-mongo:8.2 docker/mongo

docker run -d --name quizmaster-mongodb --restart unless-stopped \
  -p 27017:27017 \
  -e MONGO_INITDB_ROOT_USERNAME=<MONGO_USER from .env> \
  -e MONGO_INITDB_ROOT_PASSWORD=<MONGO_PASS from .env> \
  -v quizmaster-mongo-data:/data/db \
  quizmaster-mongo:8.2

# wait until "healthy" (about 15 s on first start)
docker inspect -f '{{.State.Health.Status}}' quizmaster-mongodb

# optional check: should print "PRIMARY"
docker exec quizmaster-mongodb mongosh --quiet -u <MONGO_USER> -p <MONGO_PASS> \
  --authenticationDatabase admin --eval 'rs.status().members[0].stateStr'
```

Then start the backend with the `dev` profile (`./gradlew bootRun`).

Notes:
- The root credentials only take effect when the data volume is empty. With an existing volume, the users stored in it stay valid.
- An existing local standalone container can be replaced by this one using the **same data volume**. The data is kept and the healthcheck converts it to a replica set on first start. Remove the old container first, never the volume.
- In Git Bash on Windows, prefix `docker exec` commands with `MSYS_NO_PATHCONV=1` if a path argument gets rewritten.

### Dokploy

`docker-compose.dokploy.yml` builds `quizmaster-mongodb` from `docker/mongo`, advertises `quizmaster-mongodb:27017`, and the backend waits for the database to be `healthy`. The `dokploy` profile connects with `authSource=admin&replicaSet=rs0`. The existing `mongo-data` volume, credentials and network are unchanged.

On the first deploy the existing standalone data is converted in place: the initdb scripts do not run again and the healthcheck runs `rs.initiate()` once. Back up the volume before deploying (e.g. `mongodump`).

### Tests

`MongoReplicaSetTest` builds the image from `docker/mongo` with Testcontainers. It checks authentication, the PRIMARY state, the idempotent initialisation, and `@Transactional` commit and rollback across two collections.

Tests that need a Docker Engine (Testcontainers) are tagged `docker`:

- `./gradlew test` (locally, and `./gradlew build` in CI on GitHub Actions) runs **all** tests, including `docker` ones. Docker must be running.
- `./gradlew test -PexcludeDockerTests` skips only the `docker`-tagged tests. The backend `Dockerfile` builds with this flag because there is no Docker Engine inside `docker build`. Do not mount the Docker socket into builds or containers to work around it.

Because the image build on Dokploy skips the `docker` tests, CI (or a local `./gradlew build`) is where they gate a change. Run it before merging.

## Using SMTP  Email Server locally

### create docker container for mailpit

docker run -d \
--name quizmaster-mailpit \
--restart unless-stopped \
-p 8025:8025 \
-p 1025:1025 \
axllent/mailpit:latest

### application.properties

mail:
    host: localhost
    port: 1025

### usage

Web UI: http://localhost:8025
SMTP: localhost:1025

## Quizmaster - Frontend

This project was generated using [Angular CLI](https://github.com/angular/angular-cli) version 19.1.7.

Go to specific location of the project first.
e.g /src/main/resources/frontend/quizmaster

### Development server

To start a local development server, run:

```bash
ng serve
```

Once the server is running, open your browser and navigate to `http://localhost:4200/`. The application will automatically reload whenever you modify any of the source files.

### Code scaffolding

Angular CLI includes powerful code scaffolding tools. To generate a new component, run:

```bash
ng generate component component-name
```

For a complete list of available schematics (such as `components`, `directives`, or `pipes`), run:

```bash
ng generate --help
```

### Building

To build the project run:

```bash
ng build
```

This will compile your project and store the build artifacts in the `dist/` directory. By default, the production build optimizes your application for performance and speed.

### Running unit tests

To execute unit tests with the [Karma](https://karma-runner.github.io) test runner, use the following command:

```bash
ng test
```

### Running end-to-end tests

For end-to-end (e2e) testing, run:

```bash
ng e2e
```

Angular CLI does not come with an end-to-end testing framework by default. You can choose one that suits your needs.

### Additional Resources

For more information on using the Angular CLI, including detailed command references, visit the [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli) page.
