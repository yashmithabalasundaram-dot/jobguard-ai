"""
JobGuard AI - Arbeitnow Public Job Board Scraper
Connects to Arbeitnow's public job API to retrieve genuine tech vacancies.
"""

from typing import List, Dict
from scrapers.base_scraper import BaseScraper
from data_cleaner import JobDataCleaner

class ArbeitnowScraper(BaseScraper):
    def __init__(self):
        super().__init__(
            source_id="src_arbeitnow",
            source_name="Arbeitnow Jobs API",
            base_url="https://www.arbeitnow.com",
            request_delay=0.5
        )
        self.endpoint = "https://www.arbeitnow.com/api/job-board-api"

    def fetch_jobs(self) -> List[Dict]:
        print(f"[{self.source_name}] Querying live public vacancies from {self.endpoint}...")
        resp = self.safe_get(self.endpoint)
        if not resp:
            return []

        try:
            data = resp.json()
            raw_items = data.get("data", [])
        except Exception as e:
            print(f"[{self.source_name}] JSON parse error: {e}")
            return []

        cleaned_jobs = []
        for item in raw_items:
            slug = item.get("slug", "")
            title = item.get("title", "")
            company = item.get("company_name", "")
            desc = item.get("description", "")
            tags = item.get("tags", [])
            remote = item.get("remote", False)
            location = item.get("location", "Remote")
            url = item.get("url", "")

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"arbeitnow_{slug[:32]}",
                "title": title,
                "company": company,
                "description": desc,
                "location": "100% Remote" if remote else location,
                "work_mode": "Remote" if remote else "Onsite",
                "skills": tags,
                "url": url,
                "type": "Full-Time",
                "posted_date": item.get("created_at", "")
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Successfully collected {len(cleaned_jobs)} genuine vacancies.")
        return cleaned_jobs

