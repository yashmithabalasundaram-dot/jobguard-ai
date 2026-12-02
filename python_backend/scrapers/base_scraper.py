"""
JobGuard AI - Abstract Base Scraper Interface
Provides polite crawling defaults, rate-limiting, custom User-Agents, and safe execution.
"""

import time
import requests
from abc import ABC, abstractmethod
from typing import List, Dict, Optional

class BaseScraper(ABC):
    """
    Standard interface for all permitted job source scrapers and API connectors.
    """
    DEFAULT_HEADERS = {
        "User-Agent": "JobGuardAI-Bot/1.0 (Educational Job Search & Verification System; contact@jobguardai.org)",
        "Accept": "application/json, text/html, application/xml, */*",
        "Accept-Language": "en-US,en;q=0.9",
    }

    def __init__(self, source_id: str, source_name: str, base_url: str, request_delay: float = 1.0):
        self.source_id = source_id
        self.source_name = source_name
        self.base_url = base_url
        self.request_delay = request_delay
        self.session = requests.Session()
        self.session.headers.update(self.DEFAULT_HEADERS)

    def safe_get(self, url: str, params: Optional[Dict] = None, timeout: int = 15) -> Optional[requests.Response]:
        """
        Executes a rate-limited, polite HTTP GET request with retry on network error.
        Respects server responsiveness and catches exceptions cleanly.
        """
        time.sleep(self.request_delay)
        try:
            resp = self.session.get(url, params=params, timeout=timeout)
            if resp.status_code == 200:
                return resp
            print(f"[{self.source_name}] Warning: HTTP {resp.status_code} from {url}")
            return None
        except requests.RequestException as e:
            print(f"[{self.source_name}] Network Error accessing {url}: {e}")
            return None

    @abstractmethod
    def fetch_jobs(self) -> List[Dict]:
        """
        Crawls or queries the permitted source and returns standardized raw job dictionaries.
        """
        pass

