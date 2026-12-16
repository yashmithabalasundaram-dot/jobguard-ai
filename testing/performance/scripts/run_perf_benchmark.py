"""
JobGuard AI - Controlled Load & Performance Benchmark Runner
Executes gradual virtual-user stages (1 -> 5 -> 15 simulated VUs) against local endpoints,
collects latency percentiles (avg, p95, max), throughput, and error rate,
and writes JSON + CSV reports under testing/performance/reports/.
"""

import csv
import json
import os
import statistics
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
import requests

API_BASE_URL = os.getenv("JOBGUARD_API_BASE_URL", "http://127.0.0.1/jobguard_ai/backend/api")
REPORT_DIR = Path(__file__).resolve().parents[1] / "reports"
REPORT_DIR.mkdir(parents=True, exist_ok=True)


def timed_get(url: str) -> tuple[int, float]:
    t0 = time.perf_counter()
    try:
        r = requests.get(url, timeout=10)
        ms = (time.perf_counter() - t0) * 1000.0
        return r.status_code, ms
    except Exception:
        ms = (time.perf_counter() - t0) * 1000.0
        return 0, ms


def run_stage(name: str, url: str, concurrency: int, total_requests: int) -> dict:
    latencies = []
    errors = 0
    t_start = time.perf_counter()
    with ThreadPoolExecutor(max_workers=concurrency) as pool:
        futures = [pool.submit(timed_get, url) for _ in range(total_requests)]
        for fut in as_completed(futures):
            code, ms = fut.result()
            latencies.append(ms)
            if code != 200:
                errors += 1
    duration_s = max(0.001, time.perf_counter() - t_start)
    lat_sorted = sorted(latencies)
    p95_idx = min(len(lat_sorted) - 1, int(len(lat_sorted) * 0.95))
    return {
        "stage": name,
        "virtual_users": concurrency,
        "requests": total_requests,
        "errors": errors,
        "error_rate_pct": round((errors / total_requests) * 100.0, 2),
        "throughput_rps": round(total_requests / duration_s, 2),
        "avg_ms": round(statistics.mean(latencies), 2),
        "p95_ms": round(lat_sorted[p95_idx], 2),
        "max_ms": round(max(latencies), 2),
    }


def main():
    stages = [
        run_stage("Baseline Search (1 VU)", f"{API_BASE_URL}/jobs/search.php?limit=20", 1, 10),
        run_stage("Light Load Search (5 VUs)", f"{API_BASE_URL}/jobs/search.php?limit=20", 5, 25),
        run_stage("Moderate Load Search (15 VUs)", f"{API_BASE_URL}/jobs/search.php?limit=20", 15, 45),
    ]
    report = {
        "target": API_BASE_URL,
        "simulated_virtual_users_note": "Controlled local benchmark using synthetic virtual users",
        "stages": stages,
    }
    json_path = REPORT_DIR / "perf_report.json"
    csv_path = REPORT_DIR / "perf_report.csv"
    json_path.write_text(json.dumps(report, indent=2), encoding="utf-8")

    with open(csv_path, "w", newline="", encoding="utf-8") as cf:
        writer = csv.DictWriter(cf, fieldnames=list(stages[0].keys()))
        writer.writeheader()
        writer.writerows(stages)

    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
