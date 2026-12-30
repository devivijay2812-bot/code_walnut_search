# Design decisions

Auth (8081) and catalog (8082) are separate Maven modules, processes and Mongo databases on the
same local MongoDB instance. A shared module owns JWT validation and role mapping. Docker Compose
builds each service artifact independently; the training setup uses one MongoDB server instance.

Search always starts with `active=true`. `q` is trimmed/lowercase and translated to a literal
range against `nameKey`; it never constructs a regex. Category is exact and allowlisted. Mongo
handles count, sort, skip and limit. Startup creates active/nameKey/_id and
active/category/nameKey/_id indexes.

JWTs are signed by the shared training HMAC secret, expire after 30 minutes, and carry a subject,
issuer and roles array. Search requires VIEWER or ADMIN; visibility updates require ADMIN. React
keeps the token in memory only and clears it on 401. Training defaults are not production secrets.
The framework `/error` endpoint is permitted so controller validation and not-found responses keep
their intended 400/404 status during Spring Security error dispatches instead of becoming 403s.

The UI debounces searches for 300 ms, aborts superseded requests, guards stale responses, resets
page on query/category changes, and exposes 401/403/transport failures visibly.

Known production gaps include asymmetric or managed signing keys, rotation, TLS, database
authentication, rate limiting, observability and cursor pagination for deep offsets. Deep offsets
are bounded by the spec's maximum page value; exact count remains a separate query and can dominate.
