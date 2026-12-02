"""
JobGuard AI - Jobicy Remote Jobs API Scraper
Retrieves public engineering and developer opportunities.
"""

from typing import List, Dict
from scrapers.base_scraper import BaseScraper
from data_cleaner import JobDataCleaner

class JobicyScraper(BaseScraper):
    def __init__(self):
        super().__init__(
            source_id="src_jobicy",
            source_name="Jobicy Remote API",
            base_url="https://jobicy.com",
            request_delay=0.5
        )
        self.endpoint = "https://jobicy.com/api/v2/remote-jobs?count=25"

    def fetch_jobs(self) -> List[Dict]:
        print(f"[{self.source_name}] Querying remote vacancies from {self.endpoint}...")
        resp = self.safe_get(self.endpoint)
        if not resp:
            return []

        try:
            data = resp.json()
            items = data.get("jobs", [])
        except Exception as e:
            print(f"[{self.source_name}] Error parsing JSON: {e}")
            return []

        cleaned_jobs = []
        for item in items:
            job_id = str(item.get("id", ""))
            title = item.get("jobTitle", "")
            company = item.get("companyName", "")
            desc = item.get("jobDescription", "")
            location = item.get("jobGeo", "Remote")
            url = item.get("url", "")
            logo = item.get("companyLogo", "")
            s_min = item.get("annualSalaryMin")
            s_max = item.get("annualSalaryMax")

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"jobicy_{job_id}",
                "title": title,
                "company": company,
                "company_logo": logo,
                "description": desc,
                "location": location,
                "work_mode": "Remote",
                "salary_min": s_min,
                "salary_max": s_max,
                "url": url,
                "type": item.get("jobType", ["Full-Time"])[0] if isinstance(item.get("jobType"), list) else "Full-Time",
                "posted_date": item.get("pubDate", "")
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Successfully collected {len(cleaned_jobs)} genuine vacancies.")
        return cleaned_jobs

