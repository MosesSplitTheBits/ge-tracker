# ge-tracker progress

A Spring Boot service that pulls Old School RuneScape Grand Exchange prices from the OSRS Wiki API, stores them in PostgreSQL, and runs in Docker.

## Stage 1: Spring Boot "hello" in Docker (DONE)

- [x] `GET /hello` endpoint
- [x] Multi-stage Dockerfile (`eclipse-temurin:21-jdk` build stage, `eclipse-temurin:21-jre` runtime stage)
- [x] Pushed to GitHub

Build and run:

```sh
docker build -t ge-tracker .
docker run --rm -p 8080:8080 ge-tracker
```

Optional polish:

- [ ] `.dockerignore`
- [ ] `README.md`

## Stage 2: PostgreSQL + price fetch (NEXT)

- [ ] Postgres via `docker-compose.yml` (app + db services) ← start here
- [ ] Spring Data JPA, DB config in `application.yml`, price entity
- [ ] `@Scheduled` job fetching the OSRS Wiki prices API
- [ ] Endpoints: price history, biggest movers, flip margins

## Stage 3: GitHub Actions (TODO)

- [ ] Build and test on every push

## Stage 4: Kubernetes (TODO)

- [ ] Run the service locally on minikube
