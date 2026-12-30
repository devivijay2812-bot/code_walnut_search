#!/usr/bin/env python3
"""Measure sequential authenticated catalog-search latency against a running stack."""

import argparse
import json
import math
import platform
import statistics
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen


def json_request(url, method="GET", body=None, token=None):
    headers = {"Accept": "application/json"}
    encoded_body = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        encoded_body = json.dumps(body).encode("utf-8")
    if token:
        headers["Authorization"] = "Bearer " + token
    request = Request(url, data=encoded_body, headers=headers, method=method)
    try:
        with urlopen(request, timeout=15) as response:
            return json.loads(response.read().decode("utf-8"))
    except (HTTPError, URLError, TimeoutError) as error:
        raise RuntimeError("request failed for " + url + ": " + str(error)) from error


def percentile(values, fraction):
    return sorted(values)[max(0, math.ceil(len(values) * fraction) - 1)]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--auth-url", default="http://127.0.0.1:8081")
    parser.add_argument("--catalog-url", default="http://127.0.0.1:8082")
    parser.add_argument("--username", default="viewer")
    parser.add_argument("--password", default="ViewerDemo123!")
    parser.add_argument("--query", default="")
    parser.add_argument("--category", default="")
    parser.add_argument("--runs", type=int, default=60)
    parser.add_argument("--warmup", type=int, default=5)
    parser.add_argument("--size", type=int, default=20)
    args = parser.parse_args()
    if args.runs < 1 or args.warmup < 0 or not 1 <= args.size <= 100:
        parser.error("runs must be positive, warmup nonnegative, and size between 1 and 100")

    login = json_request(
        args.auth_url.rstrip("/") + "/api/auth/login",
        method="POST",
        body={"username": args.username, "password": args.password},
    )
    token = login["accessToken"]
    query = {
        "q": args.query,
        "category": args.category,
        "page": 0,
        "size": args.size,
    }
    search_url = args.catalog_url.rstrip("/") + "/api/products/search?" + urlencode(query)
    latencies_ms = []
    result_total = None
    returned_count = None
    for index in range(args.warmup + args.runs):
        started = time.perf_counter()
        result = json_request(search_url, token=token)
        elapsed_ms = (time.perf_counter() - started) * 1000
        if index >= args.warmup:
            latencies_ms.append(elapsed_ms)
            result_total = result["total"]
            returned_count = len(result["items"])

    report = {
        "authUrl": args.auth_url,
        "catalogUrl": args.catalog_url,
        "query": args.query,
        "category": args.category,
        "page": 0,
        "size": args.size,
        "warmupRuns": args.warmup,
        "measuredRuns": args.runs,
        "matchingActiveProducts": result_total,
        "returnedResults": returned_count,
        "latencyMs": {
            "p50": round(statistics.median(latencies_ms), 2),
            "p95": round(percentile(latencies_ms, 0.95), 2),
            "max": round(max(latencies_ms), 2),
        },
        "host": {
            "system": platform.platform(),
            "machine": platform.machine(),
            "processor": platform.processor() or "not reported",
            "python": platform.python_version(),
        },
    }
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
