# ge-tracker

[![CI](https://github.com/MosesSplitTheBits/ge-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/MosesSplitTheBits/ge-tracker/actions/workflows/ci.yml)

A Spring Boot service that tracks Old School RuneScape Grand Exchange prices. Every 5 minutes it pulls the latest prices and trade volumes for ~4,500 items from the [OSRS Wiki prices API](https://prices.runescape.wiki/api/v1/osrs), stores them in PostgreSQL, and serves price history, profitable flips and the biggest price movers over a REST API.

I built it to learn the path from code to a running service by hand: containers, CI, and Kubernetes.

## Tech stack

- **Java 21**, **Spring Boot 4** (Spring Web MVC, Spring Data JPA, `@Scheduled`), Maven
- **PostgreSQL**
- **Docker** (multi-stage build) and **Docker Compose**
- **GitHub Actions** (build + tests on every push and pull request; image pushed to GitHub Container Registry on every push to `main`)
- **Kubernetes** on minikube
- **JUnit 5 + Mockito** for unit tests, **Testcontainers** for integration tests against a real PostgreSQL
- **Prometheus** (Micrometer + Actuator) for metrics
- **Argo CD** for GitOps deploys to Kubernetes

## Architecture

```
OSRS Wiki API (/latest, /1h)
        │  every 5 min (@Scheduled)
        ▼
  WikiClient ──► PriceFetcher ──► PriceRepository ──► PostgreSQL (prices table)
                                        ▲
                                        │
  PriceController ──► FlipService / MoverService
   /prices/{id}/history   /flips   /movers
```

- `WikiClient` calls the Wiki's `/latest` (instant buy/sell prices) and `/1h` (hourly trade volume) endpoints with Spring's `RestClient`.
- `PriceFetcher` joins the two responses by item id and saves one snapshot row per item, all with the same `fetchedAt` timestamp.
- Endpoints read from the app's own database, not the Wiki API, so requests are fast, filtering happens in SQL, and history builds up over time.

## Endpoints

| Method | Path | What it returns |
| --- | --- | --- |
| GET | `/prices/{itemId}/history` | Every stored snapshot for one item, oldest first |
| GET | `/flips?sort=roi\|profit` | Top 20 flips in the latest snapshot, sorted by margin % (`roi`, the default) or by profit per 4 hours (`profit` = margin x GE buy limit). Only items with a buy price of at least 1,000 gp, a sell price above the buy price, and at least 500 trades per hour on both sides |
| GET | `/movers` | Top 20 items by price change % over the last hour (up or down). Only items priced at least 1,000 gp with at least 500 trades per hour |
| GET | `/actuator/health/readiness`, `/actuator/health/liveness` | Health checks used by the Kubernetes probes (readiness includes the database) |
| GET | `/actuator/prometheus` | Metrics in Prometheus format, including the custom `getracker_prices_saved_total` counter |
| GET | `/hello` | Returns `Hello!` (smoke test from stage 1) |

Example (`4151` is the Abyssal whip):

```sh
curl localhost:8080/prices/4151/history
curl localhost:8080/flips              # sorted by ROI %
curl "localhost:8080/flips?sort=profit"  # sorted by profit per 4 hours
```

A `/flips` entry has this shape (numbers are illustrative):

```json
{ "itemId": 4151, "name": "Abyssal whip", "high": 1520000, "low": 1450000, "margin": 70000, "roiPercent": 4.83, "buyLimit": 70, "profitPer4h": 4900000 }
```

`/movers` needs at least an hour of collected data before it returns anything.

## Running it

### Docker Compose (simplest)

Requires Docker Desktop.

```sh
git clone https://github.com/MosesSplitTheBits/ge-tracker.git
cd ge-tracker
docker compose up --build
```

This starts PostgreSQL and the app on `localhost:8080`. The first fetch runs on startup, then every 5 minutes. Data lives in the `pgdata` named volume, so it survives restarts.

### Kubernetes (minikube)

Requires minikube and kubectl.

```sh
minikube start
kubectl create secret generic db-secret --from-literal=password=<your-password>
kubectl apply -f k8s/postgres.yaml
kubectl apply -f k8s/app.yaml
kubectl port-forward service/app 8080:8080
```

`k8s/postgres.yaml` has a PersistentVolumeClaim, a Deployment and a Service for the database. `k8s/app.yaml` has the app's Deployment and Service; it pulls the image from GitHub Container Registry (`ghcr.io/mosessplitthebits/ge-tracker`, tagged with a commit SHA), so there is no local build step. Apply the database first: Kubernetes has no startup order, so give Postgres a moment before the app starts (see the roadmap).
The DB password lives in a Kubernetes Secret (db-secret), which is created by hand so it never goes into git.

### Prometheus

With the app running on `localhost:8080`:

```sh
docker compose up -d prometheus
```

Open `localhost:9090`. `prometheus.yml` scrapes `/actuator/prometheus` on `host.docker.internal:8080` every 15 seconds. Try the query `getracker_prices_saved_total`.

### Argo CD (GitOps on minikube)

```sh
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
kubectl port-forward svc/argocd-server -n argocd 8443:443
kubectl apply -f argocd/ge-tracker-app.yaml
```

The UI is on `https://localhost:8443` (user `admin`, password from `kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath="{.data.password}" | base64 -d`). The Application syncs `k8s/` from `main` automatically, prunes removed resources and reverts manual changes (self-heal). The `db-secret` Secret still has to be created by hand.

### Tests

```sh
./mvnw test     # unit tests
./mvnw verify   # unit tests + Testcontainers integration tests (*IT)
```

The context test needs a running Postgres on `localhost:5432` (for example `docker compose up db`). The integration tests start their own Postgres container, so Docker must be running.

## Design choices

- **Multi-stage Dockerfile.** A JDK stage builds the jar, and a slim JRE stage runs it, so the final image has no compiler or build tools: smaller and a smaller attack surface. `./mvnw dependency:go-offline` runs in its own layer before the source is copied, so code changes don't re-download dependencies.
- **Service names as hostnames.** Inside Compose and Kubernetes the app reaches the database at `db`, not `localhost`, because each container has its own network namespace. The URL is overridden with the `SPRING_DATASOURCE_URL` environment variable, so the same image runs locally, in Compose, in CI and in Kubernetes.
- **Volume stored, not fetched live.** Trade volume is saved on each `Price` row instead of being fetched per request. That keeps the external API out of the request path and lets `/flips` filter in one SQL query.
- **Filtering out junk.** Sorting raw margin favoured rare, expensive items, and sorting by ROI favoured one-off silly listings. The price floor and volume threshold make the results reflect items that actually trade.
- **CD to a registry, tagged by commit.** Every push to `main` builds a multi-arch image (amd64 + arm64) and pushes it to GHCR, tagged with the commit SHA. A SHA tag is immutable, so a deployment always points at exactly one known build and rolling back means pointing at an older SHA. The GitHub Actions layer cache keeps rebuilds fast.
- **CI with a real database.** GitHub Actions starts a Postgres service container, so the Spring context test runs against a real database instead of a mock. Business logic in `MoverService` is unit tested with a mocked repository (Mockito).
- **Kubernetes self-healing and persistence.** Deleting the `db` pod makes the Deployment recreate it, and the data survives because it lives on the PersistentVolumeClaim, not in the container.

## Roadmap

Done:

- [x] Flyway migrations instead of Hibernate `ddl-auto` (Kubernetes has no startup order, so schema creation shouldn't depend on which pod starts first)
- [x] Kubernetes Secret for the database password (created by hand, never committed)
- [x] Data retention: a scheduled job deletes snapshots older than 7 days
- [x] Test polish: `@BeforeEach` setup in `MoverServiceTest`
- [x] CD: build the image in GitHub Actions and push it to GitHub Container Registry, tagged with the git commit (multi-arch, layer cache; Kubernetes pulls it from there)
- [x] Health probes: Spring Boot Actuator plus Kubernetes readiness (includes the database) and liveness probes, so rolling updates have zero downtime
- [x] Tests for `FlipService` and `ItemCatalog` (12 tests in total)
- [x] Buy limit in `/flips`, for a realistic profit per 4 hours (`buyLimit`, `profitPer4h`)
- [x] Testcontainers integration tests for the `/flips` SQL query (`PriceRepositoryIT`, 7 tests, run by `./mvnw verify` in CI)
- [x] Prometheus metrics through Actuator, plus a custom counter (`getracker.prices.saved`)
- [x] GitOps with Argo CD on minikube (automated sync with prune and self-heal)
- [x] `/flips?sort=roi|profit`: sort by ROI % in SQL, or by profit per 4 hours in memory (the buy limit comes from the cached Wiki item mapping)

Next (Stage 8, features):

- [ ] More features (to be brainstormed)

Later:

- [ ] Automate the image SHA bump in `k8s/app.yaml` (CI commit with `yq`, or Argo CD Image Updater)
- [ ] Optional `items` table with the buy limit, so the profit sort can run in SQL

Step-by-step progress is tracked in [PROGRESS.md](PROGRESS.md).
