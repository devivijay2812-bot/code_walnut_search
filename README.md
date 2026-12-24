# Catalog Search

Small independent Spring Boot 3 and React search demo. It implements the Greenfield search contract: active-only literal name-prefix matching, exact categories, deterministic sorting, server-side pagination, and basic validation. It does not include login or admin features.

## Run

Prerequisites: Docker Engine/Desktop and Docker Compose.

```sh
docker compose up --build
```

Open http://localhost:5173.

API base: http://localhost:8082

Examples:

```sh
curl "http://localhost:8082/api/products/search?q=alpha&category=TOOLS&page=0&size=2"
curl "http://localhost:8082/api/products/search?q=A%2BB&page=0&size=20"
```

## Test

```sh
docker run --rm -v "${PWD}:/workspace" -w /workspace maven:3.9.9-eclipse-temurin-21 mvn test
npm --prefix frontend install
npm --prefix frontend run build
```

The Maven unit tests mock Mongo access and do not require MongoDB.

## Verification

Use Docker Compose for the full seed and API/UI. The seed includes 50,007 products and the named Alpha/A+B fixtures. Check the API with `curl`, the UI in a browser, and run the Maven/React build commands above.

## AI usage

GitHub Copilot was used to create the scaffold, search implementation, tests, and UI. Results were checked with Docker builds, Maven tests, live HTTP queries, and a React production build.
