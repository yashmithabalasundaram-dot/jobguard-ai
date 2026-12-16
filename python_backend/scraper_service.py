"""
JobGuard AI - Master Scraping & Real-Time Job Ingestion Service
Orchestrates multi-source crawling, data cleaning with Pandas, duplicate resolution,
MySQL persistence, and background scheduling.
"""

import os
import sys
import time
import json
import argparse
import datetime
import requests
import pandas as pd
import schedule

# Ensure current directory is in path
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from data_cleaner import JobDataCleaner
from deduplication_engine import DeduplicationEngine
from scrapers.arbeitnow_scraper import ArbeitnowScraper
from scrapers.remoteok_scraper import RemoteOKScraper
from scrapers.jobicy_scraper import JobicyScraper
from scrapers.greenhouse_scraper import GreenhouseScraper
from scrapers.weworkremotely_scraper import WeWorkRemotelyScraper

PHP_INGEST_URL = os.getenv("PHP_INGEST_URL", "http://127.0.0.1/jobguard_ai/backend/api/jobs/ingest.php")

# Registered scrapers map
SCRAPER_REGISTRY = {
    "src_arbeitnow": ArbeitnowScraper,
    "src_remoteok": RemoteOKScraper,
    "src_jobicy": JobicyScraper,
    "src_greenhouse_canonical": lambda: GreenhouseScraper("canonical", "Canonical (Ubuntu) Careers"),
    "src_weworkremotely": WeWorkRemotelyScraper,
}

def clean_dict_nans(d: dict) -> dict:
    cleaned = {}
    for k, v in d.items():
        if isinstance(v, (list, dict)):
            cleaned[k] = v
        elif v is None:
            cleaned[k] = None
        else:
            try:
                cleaned[k] = None if pd.isna(v) else v
            except Exception:
                cleaned[k] = v
    return cleaned

class JobScraperService:
    def __init__(self, ingest_url: str = PHP_INGEST_URL):
        self.ingest_url = ingest_url
        self.existing_jobs_map = {}
        self._load_existing_jobs_cache()

    def _load_existing_jobs_cache(self):
        """Pre-fetches current job hashes from the backend to accelerate deduplication."""
        try:
            resp = requests.get("http://127.0.0.1/jobguard_ai/backend/api/jobs/search.php?limit=50", timeout=5)
            if resp.status_code == 200:
                data = resp.json().get("data", {}).get("jobs", [])
                for j in data:
                    h = DeduplicationEngine.generate_hash(
                        j.get("company", ""),
                        j.get("title", ""),
                        j.get("workMode", "")
                    )
                    j["duplicate_hash"] = h
                    self.existing_jobs_map[h] = j
                print(f"[ScraperService] Loaded {len(self.existing_jobs_map)} existing vacancies into memory cache.")
        except Exception as e:
            print(f"[ScraperService] Notice: Could not pre-load existing jobs cache ({e}). Will proceed with live deduplication.")

    def run_scraper(self, source_id: str) -> dict:
        """Executes a single scraper, cleans data with Pandas, deduplicates, and ingests."""
        if source_id not in SCRAPER_REGISTRY:
            print(f"[ScraperService] Error: Unknown scraper source '{source_id}'")
            return {"status": "error", "message": f"Unknown source {source_id}"}

        scraper_cls = SCRAPER_REGISTRY[source_id]
        scraper = scraper_cls()
        start_time = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")

        print(f"\n=======================================================")
        print(f"▶ Starting Crawl for: {scraper.source_name} ({source_id})")
        print(f"=======================================================")

        try:
            raw_jobs = scraper.fetch_jobs()
        except Exception as e:
            print(f"[ScraperService] Scraper execution failed: {e}")
            return {"status": "error", "error": str(e)}

        if not raw_jobs:
            print(f"[{scraper.source_name}] No jobs returned.")
            return {"status": "empty", "collected": 0}

        # Use Pandas for data cleaning and structured transformation
        df = pd.DataFrame(raw_jobs)
        # Drop entries missing title or company
        df = df.dropna(subset=["title", "company_name"])
        df = df[df["title"].str.strip() != ""]
        df = df[df["company_name"].str.strip() != ""]

        processed_jobs = []
        new_count = 0
        duplicate_count = 0
        update_count = 0

        for _, row in df.iterrows():
            job_dict = clean_dict_nans(row.to_dict())
            status, evaluated = DeduplicationEngine.evaluate_vacancy(job_dict, self.existing_jobs_map)
            evaluated = clean_dict_nans(evaluated)

            if status == "new":
                new_count += 1
                self.existing_jobs_map[evaluated["duplicate_hash"]] = evaluated
                processed_jobs.append(evaluated)
            elif status == "update":
                update_count += 1
                self.existing_jobs_map[evaluated["duplicate_hash"]] = evaluated
                processed_jobs.append(evaluated)
            else:
                duplicate_count += 1

        print(f"[{scraper.source_name}] Summary: {len(df)} total | {new_count} new | {update_count} updated | {duplicate_count} duplicates")

        # Ingest into MySQL through PHP REST API in safe batches
        chunk_size = 35
        ingest_results = []
        if processed_jobs:
            for i in range(0, len(processed_jobs), chunk_size):
                chunk = processed_jobs[i:i + chunk_size]
                chunk_payload = {
                    "source_id": source_id,
                    "jobs": chunk,
                    "logs": {
                        "started_at": start_time,
                        "completed_at": datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
                        "collected_count": len(chunk),
                        "updated_count": update_count,
                        "duplicate_count": duplicate_count if i == 0 else 0,
                        "status": "success"
                    }
                }
                res = self._submit_to_backend(chunk_payload)
                ingest_results.append(res)

        return {
            "source_id": source_id,
            "source_name": scraper.source_name,
            "collected": len(df),
            "new": new_count,
            "updated": update_count,
            "duplicates": duplicate_count,
            "batches_sent": len(ingest_results)
        }

    def _submit_to_backend(self, payload: dict) -> dict:
        """Sends sanitized jobs batch to PHP Ingestion API with prepared database transactions."""
        try:
            resp = requests.post(self.ingest_url, json=payload, timeout=30)
            if resp.status_code == 200:
                try:
                    data = resp.json()
                    print(f"[Backend Ingestion] Batch Success: {data.get('message', 'Ingested')}")
                    return data
                except Exception:
                    print(f"[Backend Ingestion] Raw 200 response: {resp.text[:100]}")
                    return {"success": True, "raw": resp.text[:100]}
            else:
                print(f"[Backend Ingestion] Warning: HTTP {resp.status_code} - {resp.text[:200]}")
                return {"error": resp.text}
        except Exception as e:
            print(f"[Backend Ingestion] Connection failed: {e}")
            return {"error": str(e)}

    def run_all(self) -> dict:
        """Runs all enabled scrapers in sequence."""
        print(f"\n========================================================")
        print(f"      JOBGUARD AI - REAL-TIME VACANCY CRAWL CYCLE       ")
        print(f"========================================================")
        overall_results = {}
        for source_id in SCRAPER_REGISTRY.keys():
            res = self.run_scraper(source_id)
            overall_results[source_id] = res
            time.sleep(1) # respectful pause between domains
        print(f"\n========================================================")
        print(f"   ALL SCRAPERS COMPLETED. VACANCIES STORED IN MYSQL!   ")
        print(f"========================================================")
        return overall_results

    def start_scheduler(self, interval_minutes: int = 360):
        """Starts automated continuous background scraping using Python Schedule."""
        print(f"[Scheduler] Initializing automated job scraper every {interval_minutes} minutes...")
        # Run once on startup
        self.run_all()

        schedule.every(interval_minutes).minutes.do(self.run_all)
        print(f"[Scheduler] Scheduler active. Waiting for next cycle...")
        while True:
            schedule.run_pending()
            time.sleep(30)

def main():
    parser = argparse.ArgumentParser(description="JobGuard AI Web Scraping & Ingestion Service")
    parser.add_argument("--run-once", action="store_true", help="Execute all enabled scrapers immediately once")
    parser.add_argument("--source", type=str, default="all", help="Execute specific source (e.g. src_arbeitnow, src_remoteok, all)")
    parser.add_argument("--schedule", action="store_true", help="Start background periodic crawler")
    parser.add_argument("--interval", type=int, default=360, help="Scheduler interval in minutes (default 360 = 6 hours)")

    args = parser.parse_args()
    service = JobScraperService()

    if args.schedule:
        service.start_scheduler(args.interval)
    elif args.source and args.source != "all":
        service.run_scraper(args.source)
    else:
        service.run_all()

if __name__ == "__main__":
    main()
