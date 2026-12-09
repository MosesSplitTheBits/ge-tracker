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

## Stage 2: PostgreSQL + price fetch (DONE, 2026-12-08)

- [x] `docker-compose.yml` with a `db` service (`postgres:18`, named volume `pgdata`)
- [x] `app` service in compose (`build: .`, port 8080, `depends_on: db`, `SPRING_DATASOURCE_URL` pointing at host `db`)
- [x] Spring Data JPA + PostgreSQL driver, datasource configured in `application.yaml`
- [x] App connects to Postgres inside compose
- [x] `Price` entity + `PriceRepository` (schema via `ddl-auto: update`)
- [x] `WikiClient` (`RestClient`, OSRS Wiki `/latest`, custom `User-Agent`)
- [x] `PriceFetcher` with `@Scheduled` every 5 min (~4,559 prices per fetch)
- [x] `GET /prices/{itemId}/history`
- [x] `GET /flips` (JPQL query: top margins in the latest fetch)
- [x] `GET /movers` (`MoverService`: latest vs ~1h ago, change % of high price)
- [x] Dockerfile dependency caching (`./mvnw dependency:go-offline` in its own layer)

Run everything:

```sh
docker compose up --build
```

Later:

- [ ] Flips: margin % (ROI) and trade volume
- [ ] Movers: filter out cheap / low-volume junk items
- [ ] Data retention (~1.3M rows/day at a 5-min fetch)

## Stage 3: GitHub Actions (DONE, 2026-12-09)

- [x] `.github/workflows/ci.yml`: build and test on every push and pull request
- [x] Postgres 16 service container with a `pg_isready` health check
- [x] `actions/checkout` and `actions/setup-java` bumped to v5
- [x] `MoverServiceTest`: 3 Mockito unit tests (change %, null old price, zero old price)

## Stage 4: Kubernetes (NEXT)

- [ ] Run the service locally on minikube
