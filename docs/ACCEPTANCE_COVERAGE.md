# Acceptance coverage map

| ID | Requirement | Test or evidence | Status |
|---|---|---|---|
| A1 | Login, BCrypt, signed 30-minute JWT, generic credential failure | `LoginControllerTest`, `LoginHttpTest` | Pass |
| A2 | Missing, invalid and expired token; viewer/admin authorization; visibility validation and 404 | `CatalogSecurityTest`, `CatalogMongoIntegrationTest` | Pass |
| A3 | Alpha/TOOLS fixtures, active filtering and stable fixture order | `CatalogMongoIntegrationTest` | Pass |
| A4 | Literal `A+B` and non-matching `.*` | `SearchQueryTest`, `CatalogMongoIntegrationTest` | Pass |
| A5 | OFFICE fixture and invalid category | `SearchQueryTest`, `CatalogMongoIntegrationTest` | Pass |
| A6 | Exact counts and pages 0, 1 and 2 | `CatalogSearchServiceTest`, `CatalogMongoIntegrationTest` | Pass |
| A7 | Bounds, no matches and malformed numeric parameters | `SearchQueryTest`, `CatalogMongoIntegrationTest` | Pass |
| A8 | Index-supported server-side query on 50,007 rows | `CatalogIndexConfig`, `CatalogMongoIntegrationTest`, measured `executionStats` and `docs/PERFORMANCE.md` | Pass |
| A9 | Login, search/filter, pagination reset, no results, invalid credentials, debounce and stale responses | `frontend/tests/catalog.spec.js`, `frontend/tests/live-catalog.spec.js` | Pass |
| A10 | Admin hide control, viewer restriction, 401 session reset and visible catalog failures | `CatalogSecurityTest`, `CatalogMongoIntegrationTest`, `frontend/tests/catalog.spec.js` | Pass |

## Timebox status

- **Done locally:** Auth/catalog separation, JWT and role enforcement, indexed literal-prefix
  search, React sign-in/search/admin UI, all 18 Maven tests, and all 9 browser tests. The four
  Mongo Testcontainers tests ran successfully against MongoDB 7.0.50; the browser suite includes a
  live Compose login/search test. The seeded-stack benchmark and query-plan evidence are recorded
  in `docs/PERFORMANCE.md`.
- **Hand-in:** The private repository contains the pushed `solution` branch and open PR #1 to
  `main`. The original brief names the source branch `candidate/solution`; the user later
  explicitly requested `solution`, so the PR follows that direction instead. A local
  `candidate/solution` branch also exists.
- **Timebox:** The work log does not record elapsed hours, so compliance with the requested
  six-hour cap cannot be independently confirmed.
