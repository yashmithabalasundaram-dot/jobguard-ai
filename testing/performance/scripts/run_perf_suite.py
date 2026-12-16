"""
JobGuard AI - Controlled Performance Benchmark Runner
Measures p50, p95, max latency, throughput, and error rate across core API endpoints
using controlled virtual user concurrency (1..20 VUs).
"""
import concurrent.futures
import json
import os
import statistics
import time
from pathlib import Path
import requests

API_BASE = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api").rstrip("/")
REPO_ROOT = Path(__file__).resolve().parents[3]
REPORT_PATH = REPO_ROOT / "testing" / "performance" / "reports" / "perf_suite_results.json"


def register_temp_user():
    ts = int(time.time() * 1000) % 1000000000
    email = f"perf_auto_{ts}@example.com"
    pwd = f"PerfAuto#{ts}!"
    phone = f"9{((ts + 77) % 1000000000):09d}"
    r = requests.post(
        f"{API_BASE}/auth/register.php",
        json={"full_name": "Perf Auto", "email": email, "phone": phone, "password": pwd},
        timeout=10,
    )
    assert r.status_code == 201, r.text
    return email, pwd, r.json()["data"]["token"]


def bench_endpoint(method: str, path: str, headers=None, params=None, json_body=None, vus: int = 10, reqs_per_vu: int = 3):
    latencies = []
    errors = 0
    t_start = time.perf_counter()

    def worker():
        nonlocal errors
        local_lats = []
        sess = requests.Session()
        for _ in range(reqs_per_vu):
            t0 = time.perf_counter()
            try:
                res = sess.request(method, f"{API_BASE}{path}", headers=headers, params=params, json=json_body, timeout=10)
                if res.status_code >= 500:
                    errors += 1
            except Exception:
                errors += 1
            local_lats.append((time.perf_counter() - t0) * 1000.0)
        return local_lats

    with concurrent.futures.ThreadPoolExecutor(max_workers=vus) as ex:
        for res_lats in ex.map(lambda _: worker(), range(vus)):
            latencies.extend(res_lats)

    total_time = max(time.perf_counter() - t_start, 0.001)
    latencies.sort()
    p95_idx = min(len(latencies) - 1, int(len(latencies) * 0.95))
    return {
        "count": len(latencies),
        "errors": errors,
        "avg_ms": round(statistics.mean(latencies), 1),
        "p50_ms": round(statistics.median(latencies), 1),
        "p95_ms": round(latencies[p95_idx], 1),
        "max_ms": round(max(latencies), 1),
        "rps": round(len(latencies) / total_time, 1),
    }


def main():
    email, pwd, token = register_temp_user()
    h = {"Authorization": f"Bearer {token}"}

    benchmarks = {
        "PERF-001": ("GET", "/dashboard/stats.php", h, None, None, 10, 500.0),
        "PERF-002": ("GET", "/jobs/search.php", h, {"limit": 20}, None, 10, 400.0),
        "PERF-003": ("GET", "/applications/list.php", h, None, None, 10, 300.0),
        "PERF-004": ("GET", "/vault/list.php", h, None, None, 10, 250.0),
        "PERF-005": ("GET", "/profile/get.php", h, None, None, 10, 200.0),
        "PERF-006": ("GET", "/notifications/list.php", h, None, None, 10, 250.0),
        "PERF-007": ("GET", "/placements/list.php", h, None, None, 10, 250.0),
        "PERF-009": ("POST", "/auth/login.php", None, None, {"email": email, "password": pwd}, 5, 450.0),
    }

    results = {}
    for tid, (m, p, hdr, prm, jb, vus, sla_ms) in benchmarks.items():
        stats = bench_endpoint(m, p, headers=hdr, params=prm, json_body=jb, vus=vus, reqs_per_vu=3)
        passed = stats["errors"] == 0 and stats["p95_ms"] <= sla_ms
        results[tid] = {
            "status": "Passed" if passed else "Failed",
            "actual": f"p95={stats['p95_ms']}ms (SLA<={sla_ms}ms), avg={stats['avg_ms']}ms, rps={stats['rps']}, errors={stats['errors']}",
            "stats": stats,
        }

    # Cleanup synthetic user
    requests.post(f"{API_BASE}/auth/delete_account.php", headers=h, timeout=8)

    REPORT_PATH.parent.mkdir(parents=True, exist_ok=True)
    REPORT_PATH.write_text(json.dumps(results, indent=2), encoding="utf-8")
    for k, v in results.items():
        print(f"{k}: {v['status']} | {v['actual']}")


if __name__ == "__main__":
    main()
