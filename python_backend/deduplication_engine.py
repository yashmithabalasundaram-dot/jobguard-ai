"""
JobGuard AI - Duplicate Detection & Cross-Source Conflict Resolution Engine
Prevents duplicate job listings, consolidates cross-posted vacancies, and prioritizes
official company career portal links.
"""

import hashlib
import re
from typing import Dict, Tuple, Optional

class DeduplicationEngine:
    """
    Computes robust canonical hashes and determines whether a vacancy is new,
    a cross-source duplicate, or an update to an existing vacancy.
    """

    @staticmethod
    def generate_hash(company_name: str, job_title: str, location: str = "") -> str:
        """
        Creates a deterministic SHA-256 hash using normalized company, title, and work mode.
        Ignores minor spelling variations, whitespace, and punctuation.
        """
        c_clean = re.sub(r"[^\w\s]", "", company_name.lower().strip())
        t_clean = re.sub(r"[^\w\s]", "", job_title.lower().strip())
        l_clean = re.sub(r"[^\w\s]", "", location.lower().strip())

        # Collapse common abbreviations in title
        t_clean = re.sub(r"\bsr\b", "senior", t_clean)
        t_clean = re.sub(r"\bjr\b", "junior", t_clean)
        t_clean = re.sub(r"\beng\b", "engineer", t_clean)
        t_clean = re.sub(r"\bdev\b", "developer", t_clean)
        t_clean = re.sub(r"\s+", " ", t_clean).strip()
        c_clean = re.sub(r"\s+", " ", c_clean).strip()

        key = f"{c_clean}|{t_clean}|{l_clean}"
        return hashlib.sha256(key.encode("utf-8")).hexdigest()

    @staticmethod
    def is_official_company_url(url: str, company_name: str) -> bool:
        """Checks if URL points directly to company domain or primary ATS (greenhouse, lever, workday)."""
        lower_url = url.lower()
        if any(ats in lower_url for ats in ["greenhouse.io", "lever.co", "myworkdayjobs.com", "smartrecruiters.com", "ashbyhq.com"]):
            return True
        c_name = re.sub(r"[^\w]", "", company_name.lower())
        if len(c_name) > 3 and c_name in lower_url:
            return True
        return False

    @classmethod
    def evaluate_vacancy(cls, job_dict: Dict, existing_jobs_map: Dict[str, Dict]) -> Tuple[str, Optional[Dict]]:
        """
        Evaluates a candidate scraped vacancy against the map of existing jobs.
        Returns:
            - status: 'new' | 'update' | 'skip'
            - merged_job: dictionary with best attributes if update, or None if skip
        """
        dup_hash = cls.generate_hash(
            job_dict.get("company_name", ""),
            job_dict.get("title", ""),
            job_dict.get("work_mode", "")
        )
        job_dict["duplicate_hash"] = dup_hash

        # Check if hash already exists in active listings
        existing = existing_jobs_map.get(dup_hash)
        if not existing:
            # Check by external URL directly
            for h, ex in existing_jobs_map.items():
                if ex.get("external_url") and ex["external_url"] == job_dict.get("external_url"):
                    existing = ex
                    break

        if not existing:
            return "new", job_dict

        existing["duplicate_hash"] = dup_hash
        # Found match: determine if this source offers a better official link or richer description
        existing_url = existing.get("external_url", "")
        new_url = job_dict.get("external_url", "")
        existing_desc = existing.get("description", "")
        new_desc = job_dict.get("description", "")

        is_new_official = cls.is_official_company_url(new_url, job_dict.get("company_name", ""))
        is_ex_official = cls.is_official_company_url(existing_url, existing.get("company_name", ""))

        merged = dict(existing)
        merged["duplicate_hash"] = dup_hash
        needs_update = False

        # Prefer official application link
        if is_new_official and not is_ex_official and new_url:
            merged["external_url"] = new_url
            merged["source_name"] = job_dict.get("source_name", merged.get("source_name"))
            needs_update = True

        # Prefer richer, longer description
        if len(new_desc) > len(existing_desc) + 100:
            merged["description"] = new_desc
            merged["skills"] = list(set(existing.get("skills", []) + job_dict.get("skills", [])))
            needs_update = True

        # Refresh active status & salary if published
        if not existing.get("salary_min") and job_dict.get("salary_min"):
            merged["salary_min"] = job_dict.get("salary_min")
            merged["salary_max"] = job_dict.get("salary_max")
            merged["salary"] = job_dict.get("salary")
            needs_update = True

        merged["is_active"] = 1
        merged["last_scraped_at"] = job_dict.get("last_scraped_at")

        if needs_update:
            return "update", merged
        return "skip", existing
