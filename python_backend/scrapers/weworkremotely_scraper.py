"""
JobGuard AI - We Work Remotely RSS Feed Scraper (BeautifulSoup XML)
Parses permitted public programming job RSS feeds using BeautifulSoup.
"""

from typing import List, Dict
import warnings
from bs4 import BeautifulSoup, XMLParsedAsHTMLWarning
from scrapers.base_scraper import BaseScraper
from data_cleaner import JobDataCleaner

warnings.filterwarnings("ignore", category=XMLParsedAsHTMLWarning)

class WeWorkRemotelyScraper(BaseScraper):
    def __init__(self):
        super().__init__(
            source_id="src_weworkremotely",
            source_name="We Work Remotely RSS",
            base_url="https://weworkremotely.com",
            request_delay=0.5
        )
        self.rss_url = "https://weworkremotely.com/categories/remote-programming-jobs.rss"

    def fetch_jobs(self) -> List[Dict]:
        print(f"[{self.source_name}] Fetching RSS XML feed from {self.rss_url}...")
        resp = self.safe_get(self.rss_url)
        if not resp:
            return []

        soup = BeautifulSoup(resp.content, "html.parser")
        items = soup.find_all("item")
        cleaned_jobs = []

        for idx, item in enumerate(items):
            title_node = item.find("title")
            raw_title = title_node.get_text(strip=True) if title_node else "Remote Developer"

            # WWR RSS titles are formatted as "Company Name: Job Title"
            if ":" in raw_title:
                parts = raw_title.split(":", 1)
                company = parts[0].strip()
                title = parts[1].strip()
            else:
                company = "Remote Tech Employer"
                title = raw_title

            link_node = item.find("link") or item.find("guid")
            url = link_node.get_text(strip=True) if link_node else ""

            desc_node = item.find("description")
            desc_html = desc_node.get_text() if desc_node else ""

            pubdate_node = item.find("pubdate")
            posted_date = pubdate_node.get_text(strip=True) if pubdate_node else ""

            raw_dict = {
                "source_id": self.source_id,
                "source_name": self.source_name,
                "id": f"wwr_{idx+1}",
                "title": title,
                "company": company,
                "description": desc_html,
                "location": "Worldwide (Remote)",
                "work_mode": "Remote",
                "url": url,
                "type": "Full-Time",
                "posted_date": posted_date
            }
            cleaned = JobDataCleaner.clean_and_normalize(raw_dict)
            cleaned_jobs.append(cleaned)

        print(f"[{self.source_name}] Successfully parsed {len(cleaned_jobs)} positions from RSS feed.")
        return cleaned_jobs
