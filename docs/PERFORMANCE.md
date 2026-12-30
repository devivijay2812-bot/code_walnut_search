# Performance evidence

## Measured result

Measured on 2026-12-30 against the rebuilt Docker Compose stack and its seeded MongoDB collection.
This is a local observation, not a cross-machine performance guarantee.

| Environment | Result |
|---|---|
| OS / CPU | Windows 11 (10.0.26300), 13th Gen Intel Core i5-13420H, 15.6 GiB host RAM |
| Java / Python | Java 21.0.12.1, Python 3.14.6 |
| Docker Engine / MongoDB | Docker 27.5.1, MongoDB 7.0.50 |
| Seed | 50,007 products |
| Query | `q=Item 0`, `category=TOOLS`, page 0, size 20 |
| Matching active products / returned page | 15,686 / 20 |
| Sequential authenticated search latency (60 measured after 5 warmups) | p50 37.81 ms, p95 56.31 ms, max 64.59 ms |

The warmed p95 was below the diagnostic 200 ms target on this host. The benchmark includes
application request handling and the exact-count query as well as fetching the first result page.
The measurements are sequential and do not represent concurrent-load capacity.

MongoDB `explain("executionStats")` for the page query reported a winning
`LIMIT -> FETCH -> IXSCAN` plan using `active_1_category_1_nameKey_1__id_1`, with bounds on active,
category and the normalized prefix. It returned 20 documents after examining 20 index keys and
20 documents; MongoDB reported `executionTimeMillis: 0` (rounded to whole milliseconds). This
explain is for the page query; the service's exact count is a separate query.

## Reproducible measurement

```sh
docker compose up --build -d
docker version --format '{{.Server.Version}}'
docker compose exec mongo mongosh --quiet --eval 'db.version()'
docker compose exec mongo mongosh catalog --quiet --eval 'db.products.countDocuments({})'
python scripts/benchmark.py --query "Item 0" --category TOOLS --runs 60 --warmup 5
docker compose exec mongo mongosh catalog --quiet --eval 'db.products.find({active:true,category:"TOOLS",nameKey:{$gte:"item 0",$lt:"item 1"}}).sort({nameKey:1,_id:1}).limit(20).explain("executionStats")'
```

The benchmark logs into auth, makes sequential authenticated searches, and reports p50, p95, max,
total matching active rows, returned page size, and host/Python metadata. The commands above were
run against the 50,007-row seed; the observed winning plan and execution statistics are recorded
above. Do not treat index declarations alone as proof of index use.

No before/after comparison is reported: the starter search was intentionally unimplemented, so it
does not provide a correct result/latency baseline for this query.

## Query/index trade-offs

Startup creates `active_1_nameKey_1__id_1` and
`active_1_category_1_nameKey_1__id_1`. Search always filters `active=true`; an optional normalized
prefix uses an inclusive lower and exclusive upper bound on `nameKey`; category is exact. Mongo
sorts by `nameKey`, then `_id`, and applies skip/limit. Exact count is a separate query and may
dominate broad searches; the spec bounds page to 1000, but large offsets can still cost more.
