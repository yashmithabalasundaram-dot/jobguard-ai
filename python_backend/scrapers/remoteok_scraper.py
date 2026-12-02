"""
JobGuard AI - RemoteOK Public Job Feed Scraper
Retrieves public verified remote engineering vacancies.
"""

from typing import List, Dict
from scrapers.base_scraper import BaseScraper
from data_cleaner import JobDataCleaner

class RemoteOKScraper(BaseScraper):
    def __init__(self):
        super().__init__(
            source_id="src_remoteok",
            source_name="RemoteOK Public Feed",
            base_url="https://remoteok.com",
            request_delay=1.0
        )
        self.endpoint = "https://remoteok.com/api"

    def fetch_jobs(self) -> List[Dict]:
        print(f"[{self.source_name}] Querying remote vacancies from {self.endpoint}...")
        resp = self.safe_get(self.endpoint)
        if not resp:
            return []

        try:
            items = resp.json()
        except Exception as e:
            print(f"[{self.source_name}] Error parsing JSON: {e}")
            return []

        # The first item in remoteok API is often metadata (e.g. legal disclaimer)
        cleaned_jobs = []
        for item in items:
            if not isinstance(item, dict) or "position" not in item:
                continue

            job_id = str(item.get("id", ""))
            title = item.get("position", "")
            company = item.get("company", "")
            desc = item.get("description", "")
            tags = item.get("tags", [])
            location = item.get("location") or "Worldwide (Remote)"
            salary_min = item.get("salary_min")
            salary_max = item.get("salary_max")
            url = item.get("url") or item.get("apply_url", "")
            if url and not url.startswith("http"):
                url = f"https://remoteok.com{url}"

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"remoteok_{job_id}",
                "title": title,
                "company": company,
                "company_logo": item.get("company_logo", ""),
                "description": desc,
                "location": location,
                "work_mode": "Remote",
                "skills": tags,
                "salary_min": salary_min,
                "salary_max": salary_max,
                "url": url,
                "type": "Full-Time",
                "posted_date": item.get("date", "")
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Successfully collected {len(cleaned_jobs)} genuine vacancies.")
        return cleaned_jobs

