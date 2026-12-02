"""
JobGuard AI - Greenhouse Public Career Board Scraper (BeautifulSoup)
Scrapes official verified company vacancies directly from employer Greenhouse boards.
"""

from typing import List, Dict
from bs4 import BeautifulSoup
from scrapers.base_scraper import BaseScraper
from data_cleaner import JobDataCleaner

class GreenhouseScraper(BaseScraper):
    """
    Connects to official company career pages hosted on Greenhouse public boards
    (e.g., Automattic, Docker, GitLab). Uses BeautifulSoup to parse HTML and structured endpoints.
    """
    def __init__(self, company_slug: str = "automattic", company_display_name: str = "Automattic (WordPress)"):
        super().__init__(
            source_id=f"src_greenhouse_{company_slug}",
            source_name=f"{company_display_name} Careers (Greenhouse)",
            base_url=f"https://boards.greenhouse.io/{company_slug}",
            request_delay=0.5
        )
        self.company_slug = company_slug
        self.company_display_name = company_display_name
        self.api_endpoint = f"https://boards-api.greenhouse.io/v1/boards/{company_slug}/jobs?content=true"

    def fetch_jobs(self) -> List[Dict]:
        print(f"[{self.source_name}] Accessing official company openings from {self.api_endpoint}...")
        resp = self.safe_get(self.api_endpoint)
        if not resp:
            # Fallback to HTML scraping with BeautifulSoup
            return self._fetch_via_html_scraping()

        try:
            data = resp.json()
            items = data.get("jobs", [])
        except Exception:
            return self._fetch_via_html_scraping()

        cleaned_jobs = []
        for item in items:
            job_id = str(item.get("id", ""))
            title = item.get("title", "")
            location = item.get("location", {}).get("name", "Remote")
            url = item.get("absolute_url", "")
            raw_content = item.get("content", "")

            # Use BeautifulSoup to parse HTML content
            soup = BeautifulSoup(raw_content, "html.parser")
            plain_desc = soup.get_text(separator=" ")

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"gh_{self.company_slug}_{job_id}",
                "title": title,
                "company": self.company_display_name,
                "company_website": "https://automattic.com",
                "description": plain_desc or title,
                "location": location,
                "work_mode": "Remote" if "remote" in location.lower() or "anywhere" in location.lower() else "Hybrid",
                "url": url,
                "type": "Full-Time",
                "posted_date": item.get("updated_at", "")
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Successfully collected {len(cleaned_jobs)} genuine vacancies.")
        return cleaned_jobs

    def _fetch_via_html_scraping(self) -> List[Dict]:
        """Scrapes the public career board HTML using BeautifulSoup."""
        print(f"[{self.source_name}] Parsing public board HTML from {self.base_url} using BeautifulSoup...")
        resp = self.safe_get(self.base_url)
        if not resp:
            return []

        soup = BeautifulSoup(resp.text, "html.parser")
        job_rows = soup.find_all("div", class_="opening")
        cleaned_jobs = []

        for row in job_rows:
            a_tag = row.find("a")
            if not a_tag:
                continue
            title = a_tag.get_text(strip=True)
            url = a_tag.get("href", "")
            if url and not url.startswith("http"):
                url = f"https://boards.greenhouse.io{url}"

            loc_span = row.find("span", class_="location")
            location = loc_span.get_text(strip=True) if loc_span else "Remote"

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"gh_html_{len(cleaned_jobs)+1}",
                "title": title,
                "company": self.company_display_name,
                "company_website": "https://automattic.com",
                "description": f"{title} position at {self.company_display_name}. Location: {location}.",
                "location": location,
                "work_mode": "Remote",
                "url": url,
                "type": "Full-Time"
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Collected {len(cleaned_jobs)} positions via BeautifulSoup HTML parser.")
        return cleaned_jobs

