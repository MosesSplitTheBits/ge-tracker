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
- [x] `README.md`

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

## Stage 3: GitHub Actions (DONE, 2026-12-09)

- [x] `.github/workflows/ci.yml`: build and test on every push and pull request
- [x] Postgres service container (the `pg_isready` health check and the move to Postgres 18 came later, in Stage 5)
- [x] `actions/checkout` and `actions/setup-java` bumped to v5
- [x] `MoverServiceTest`: 3 Mockito unit tests (change %, null old price, zero old price)

## Stage 4: Kubernetes locally with minikube (DONE, 2026-12-09)

- [x] Image `ge-tracker:1` loaded into the cluster with `minikube image load`
- [x] `k8s/postgres.yaml`: PVC `db-data` + `db` Deployment (volume mounted at `/var/lib/postgresql`) + `db` Service
- [x] `k8s/app.yaml`: `app` Deployment + Service (datasource pointing at `db`)
- [x] Self-healing verified (deleted pod is recreated)
- [x] Data persistence verified after deleting the `db` pod

Run it:

```sh
kubectl apply -f k8s/
kubectl port-forward service/app 8080:8080
```

## Later

- [x] Flips: margin + ROI % (2026-12-10/11)
  - `Flip` record + `FlipService`; `GET /flips` returns margin and ROI %
  - Sorted by ROI in the query, with `low >= 1000`
  - Trade-volume filter: `highVolume` and `lowVolume >= 500` (from the Wiki `/1h` endpoint, stored on `Price`)
- [x] Movers: skip cheap / low-volume junk (2026-12-11)
  - Latest `high >= 1000` and `highVolume >= 500`
  - New `skipLowVolumeItems` test in `MoverServiceTest`
- [x] Flyway migrations, data retention, Kubernetes Secret and `@BeforeEach`: done in Stage 5 (below)
- [ ] Behaviour-style test names (moved to Stage 6)

## Stage 5: Production hardening (DONE, 2026-12-13)

- [x] Flyway migrations: `V1` prices table, `V2` index on `fetched_at`, `V3` volume columns. Hibernate set to `ddl-auto: validate`
- [x] Kubernetes Secret (`db-secret`) for the DB password, read with `secretKeyRef` in both manifests
- [x] 7-day data retention job (runs hourly)
- [x] CI: Postgres 18 service container with a `pg_isready` health check
- [x] Code split into feature packages (`price`, `wiki`, `flip`, `mover`)
- [x] Item names from the Wiki `/mapping` endpoint (in-memory cache)
- [x] `@BeforeEach` in `MoverServiceTest`
- [x] `README.md`

## Stage 6: Delivery and observability (DONE, 2026-12-15)

- [x] CD: GitHub Actions builds the Docker image and pushes it to GitHub Container Registry, tagged with the git commit (no more hand-made `ge-tracker:3`) (DONE, 2026-12-14)
  - `.github/workflows/docker.yml`: on every push to `main`, logs in to GHCR with `GITHUB_TOKEN` and pushes `ghcr.io/mosessplitthebits/ge-tracker:<commit sha>`
  - Multi-arch image (`linux/amd64` + `linux/arm64`) via QEMU + Buildx, so it runs on CI runners and on an Apple Silicon Mac
  - GitHub Actions layer cache (`cache-from` / `cache-to: type=gha`) for faster builds
  - Package is public, so anyone (and minikube) can pull it without logging in
  - `k8s/app.yaml` now pulls the image from GHCR instead of a hand-loaded `ge-tracker:3`
- [x] `MoverServiceTest` `@BeforeEach` and `ItemCatalog` mock committed, CI green (2026-12-14)
- [x] Health probes (2026-12-15)
  - `spring-boot-starter-actuator`; readiness group includes `readinessState` and `db`, so the pod is only "ready" when it can reach Postgres
  - Hikari `connection-timeout: 3000` so the health check fails fast when the db is down
  - `k8s/app.yaml`: readiness probe on `/actuator/health/readiness`, liveness probe on `/actuator/health/liveness`
  - Rolling update to a new image SHA verified with zero downtime: the old pod keeps serving until the new one is ready
  - Readiness verified on minikube (2026-12-17): with `db` scaled to 0 the app pod went to 0/1 and kept Running with no restart, and it came back to 1/1 when `db` returned
- [x] Tests (2026-12-15)
  - `FlipServiceTest` (3 tests) and `ItemCatalogTest` (4 tests), 12 tests green in total
- [x] Buy limit in `/flips` (2026-12-15)
  - `ItemCatalog` now keeps the full `WikiItem` (name + GE buy `limit`) per item id
  - `Flip` has `buyLimit` and `profitPer4h` (margin x buy limit; `null` when the limit is unknown)

## Stage 7: Testing, metrics and GitOps (DONE, 2026-12-19)

- [x] Testcontainers integration tests for `PriceRepository.findTopRoi` (the ROI sort and filters live in SQL, so only a real database can test them)
  - `PriceRepositoryIT`: `@DataJpaTest` + `@Testcontainers` with a throwaway `postgres:18` container (`@ServiceConnection`), schema created by the Flyway migrations
  - 7 tests: empty table, sort by ROI highest first, 1000 gp price floor, 500-volume floor on both sides, missing prices, latest snapshot only, limit
  - `maven-failsafe-plugin` runs `*IT` classes; CI now runs `./mvnw verify` instead of `package`, so the integration tests run on GitHub Actions
- [x] Prometheus metrics through Actuator, plus a custom metric
  - `micrometer-registry-prometheus`; `/actuator/prometheus` exposed (`management.endpoints.web.exposure.include: health, prometheus`)
  - Custom counter `getracker.prices.saved` in `PriceFetcher` (incremented by the number of prices saved per fetch)
  - `prometheus` service in `docker-compose.yml` scraping `host.docker.internal:8080` every 15s (`prometheus.yml`); target UP and the counter visible in the Prometheus UI
- [x] GitOps with Argo CD on minikube
  - Argo CD installed in the `argocd` namespace, UI through `kubectl port-forward`
  - `argocd/ge-tracker-app.yaml`: Application watching `k8s/` on `main`, automated sync with `prune` and `selfHeal`
  - Self-heal verified: scaling the app by hand is reverted to what git says
  - Deploys now come from git: a push that changes `k8s/` (for example a new image SHA) is synced by Argo CD, no `kubectl apply` needed

## Stage 8: Features (IN PROGRESS)

- [x] `/flips?sort=roi|profit` (DONE, 2026-12-21)
  - `@RequestParam sort` on `/flips`, default `roi` (unchanged behaviour)
  - `sort=roi`: `findTopRoi` sorts by ROI in SQL and takes 20
  - `sort=profit`: new `PriceRepository.findLatestFlippable()` returns all latest prices that pass the filters (no limit); `FlipService.topByProfit` builds the flips, sorts by `profitPer4h` (margin x buy limit) in Java and takes 20. The buy limit lives in the in-memory `ItemCatalog`, not in the database, so this sort can't happen in SQL
  - Both queries now also require `high > low`, which drops crossed or stale quotes (negative margins)
  - `toFlip` helper shared by both paths in `FlipService`
  - `PriceRepositoryIT` green, CI green
- [ ] Brainstorm further features (NEXT session)

## Later / parked

- [ ] Automate the image SHA bump in `k8s/app.yaml` (a CI step that commits the new tag with `yq`, or Argo CD Image Updater), so a push to `main` deploys without a manual edit
- [ ] Optional: an `items` table with `buy_limit`, so `sort=profit` can be done in SQL with a JOIN instead of in memory
