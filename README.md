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
- **JUnit 5 + Mockito** for unit tests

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
| GET | `/flips` | Top 20 items by margin % (ROI) in the latest snapshot. Only items with a buy price of at least 1,000 gp and at least 500 trades per hour on both sides |
| GET | `/movers` | Top 20 items by price change % over the last hour (up or down). Only items priced at least 1,000 gp with at least 500 trades per hour |
| GET | `/actuator/health/readiness`, `/actuator/health/liveness` | Health checks used by the Kubernetes probes (readiness includes the database) |
| GET | `/hello` | Returns `Hello!` (smoke test from stage 1) |

Example (`4151` is the Abyssal whip):

```sh
curl localhost:8080/prices/4151/history
curl localhost:8080/flips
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

### Tests

```sh
./mvnw test
```

The context test needs a running Postgres on `localhost:5432` (for example `docker compose up db`).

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

Next (Stage 7):

- [ ] Testcontainers integration test for the `/flips` SQL query
- [ ] Prometheus metrics through Actuator, plus a custom metric
- [ ] GitOps with Argo CD on minikube

Later (Stage 8, features):

- [ ] `/flips?sort=roi|profit`
- [ ] More features (to be brainstormed)

Step-by-step progress is tracked in [PROGRESS.md](PROGRESS.md).
