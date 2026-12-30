# Agentic work log

## Plan and review

Prioritized authentication/authorization, then indexed search and paging, then browser behavior,
then measured performance and documentation. Compared each change to the assignment's spec rather
than treating a successful build as acceptance proof. Implemented separate auth and catalog Maven
modules, processes and databases, with JWT validation shared in a small library module.

## Challenged proposal

The initial shortcut was to keep one API process and one Mongo database. Re-reading the assignment's
service-boundary requirement showed that this would not meet the auth/catalog separation, so the
implementation was changed to separate Maven modules and independently built services with distinct
`auth` and `catalog` databases. Shared JWT validation is isolated in `shared-security`.

## Substantive examples and verification

| Example | AI-assisted proposal/change | Independent verification |
|---|---|---|
| Token security | Use BCrypt for stored credentials and short-lived signed JWTs with server-derived roles | `LoginControllerTest` decodes the issued JWT, checks issuer/subject/role/expiry, and verifies wrong and unknown credentials have the same 401 reason. `LoginHttpTest` checks blank and invalid input over MockMvc. Both passed in `mvn test`. |
| Search behavior | Avoid user-derived regex; apply a normalized literal range and keep count/sort/skip/limit in Mongo | `SearchQueryTest` checks normalization and the literal `A+B` upper bound; `CatalogSearchServiceTest` checks skip, limit and deterministic sort. All four Mongo integration tests passed against MongoDB 7.0.50, and the 50,007-row benchmark and explain plan confirmed the seeded search behavior. |
| Authorization and UI race handling | Enforce role checks in the API and abort superseded browser searches | `CatalogSecurityTest` passed missing, bad-signature, expired, viewer and admin JWT cases. All nine Playwright cases passed, including live login/search, category/page reset, empty results, visible API failures, viewer/admin controls, debounce and delayed stale responses. |
| Dependency maintenance | Upgrade Vite past the audit-reported affected range and add browser tests | `npm audit` reported zero vulnerabilities; `npm run build` passed; `npm run test:e2e -- --workers=1` passed all nine cases. |

## Verification record

- `mvn -B -q test`: all 18 Java tests passed, including all 4 Mongo Testcontainers acceptance
  tests against MongoDB 7.0.50. Running the integration tests exposed that Spring Security was
  rejecting `/error` dispatches for controller-generated 400/404 responses; permitting the
  framework error endpoint restored those intended HTTP statuses, and the integration suite
  passed afterward.
- `npm --prefix frontend run build`: passed; `npm --prefix frontend audit --audit-level=moderate`:
  zero vulnerabilities.
- `npm --prefix frontend run test:e2e -- --workers=1`: all 9 browser tests passed, including the
  live Compose login/search case, category/page reset, no-results state, and visible catalog errors.
- Compose started successfully; MongoDB reported 50,007 seeded products and version 7.0.50.
  Auth/catalog health, live login and search were verified.
- `py -3 scripts\\benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5`: 15,686
  matches, 20 results; p50 37.81 ms, p95 56.31 ms, max 64.59 ms on the host recorded in
  `docs/PERFORMANCE.md`.
- MongoDB `executionStats` selected the category/name prefix index and examined 20 keys and 20
  documents for the first 20 results.
- `docker compose config --quiet`, `git diff --check`, and `py -3 -m py_compile
  scripts\\benchmark.py` passed earlier in this work; no dependency manifests were changed after
  those checks.

## Timebox status

- **Done locally:** Implementation, all Java and browser tests, full seeded Compose smoke checks,
  measured benchmark and explain evidence, and assignment documentation.
- **Hand-in:** Pushed to the private repository's `solution` branch; PR #1 to `main` is open.
  The original brief requested `candidate/solution`, but the user later directed the push to
  `solution`. The local `candidate/solution` branch remains available.
- **Timebox:** Elapsed work hours were not tracked, so the requested six-hour limit cannot be
  confirmed from this log.
