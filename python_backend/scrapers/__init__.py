"""
JobGuard AI - Scrapers Package
Exposes all modular job board scrapers and connectors.
"""

from scrapers.base_scraper import BaseScraper
from scrapers.arbeitnow_scraper import ArbeitnowScraper
from scrapers.remoteok_scraper import RemoteOKScraper
from scrapers.jobicy_scraper import JobicyScraper
from scrapers.greenhouse_scraper import GreenhouseScraper
from scrapers.weworkremotely_scraper import WeWorkRemotelyScraper

ALL_SCRAPERS = [
    ArbeitnowScraper,
    RemoteOKScraper,
    JobicyScraper,
    GreenhouseScraper,
    WeWorkRemotelyScraper
]

