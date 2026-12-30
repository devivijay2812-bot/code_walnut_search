# Catalog Search

Spring Boot 3 and React product search demo. The Maven `auth-service` and `catalog-service` modules
run as separate API processes and use separate Mongo databases on the same local MongoDB instance.
Search is active-only literal name-prefix matching with exact categories, deterministic ordering,
Mongo-side pagination, JWT authorization, and admin visibility updates.

## Run

Prerequisites: Docker Engine/Desktop and Docker Compose.

```sh
docker compose up --build
```

Open http://localhost:5173.

Auth API: http://localhost:8081; Catalog API: http://localhost:8082

Examples:

```sh
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl "http://localhost:8082/api/products/search?q=alpha&category=TOOLS&page=0&size=2"
curl "http://localhost:8082/api/products/search?q=A%2BB&page=0&size=20"
```

## Test

```sh
mvn test
npm --prefix frontend ci
npm --prefix frontend run build
npm --prefix frontend exec -- playwright install chromium
npm --prefix frontend run test:e2e
docker compose up --build -d
npm --prefix frontend run test:e2e:live
python scripts/benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5
```

Demo accounts:

| Username | Password | Role |
|---|---|---|
| viewer | ViewerDemo123! | VIEWER |
| admin | AdminDemo123! | ADMIN |

The Maven unit and MVC security tests do not require MongoDB. Four Testcontainers Mongo integration
tests run when Docker is available and are skipped otherwise. Playwright starts Vite and stubs API
responses, so `test:e2e` does not require the Compose stack. `test:e2e:live` uses the real seeded
services. The benchmark also requires the full Compose stack.

## Verification

Use Docker Compose for the full seed and API/UI. The seed includes 50,007 products and the named
Alpha/A+B fixtures. If a previous local seed is in the Mongo volume, refresh only this training
volume with `docker compose down -v` before starting the stack. Verify the seed and query plan:

```sh
docker compose exec mongo mongosh catalog --quiet --eval 'db.products.countDocuments({})'
docker compose exec mongo mongosh catalog --quiet --eval 'db.products.find({active:true,category:"TOOLS",nameKey:{$gte:"item 0",$lt:"item 1"}}).sort({nameKey:1,_id:1}).limit(20).explain("executionStats")'
```

Run the API health, tests, frontend build and benchmark commands above.

## AI usage

GitHub Copilot was used to implement and review search, auth, UI and tests. See
`docs/AGENTIC_WORK_LOG.md` for concrete work examples and verification evidence.
