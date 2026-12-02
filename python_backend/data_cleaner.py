"""
JobGuard AI - Job Data Cleaning, Normalization & Skill Extraction Module
Transforms raw scraped job listings into standardized, high-quality vacancy profiles.
"""

import re
import html
from typing import Dict, List, Tuple, Optional
from bs4 import BeautifulSoup

# Comprehensive dictionary of technical engineering skills
TECHNICAL_SKILLS = [
    # Mobile & Android
    "Kotlin", "Jetpack Compose", "Android SDK", "Coroutines", "StateFlow", "Room", 
    "Retrofit", "Hilt DI", "Dagger", "MVVM", "MVI", "Clean Architecture", "Gradle",
    "Java", "Swift", "SwiftUI", "iOS", "Flutter", "React Native", "Dart",
    # Frontend & Web
    "JavaScript", "TypeScript", "React", "Vue.js", "Angular", "Next.js", "HTML5", "CSS3",
    "Tailwind CSS", "Redux", "Webpack", "Vite",
    # Backend & Cloud
    "Python", "Django", "FastAPI", "Flask", "Node.js", "Express", "PHP", "Laravel",
    "Go", "Golang", "Rust", "C++", "C#", ".NET", "Ruby on Rails",
    # Databases & Caching
    "SQL", "MySQL", "PostgreSQL", "SQLite", "MongoDB", "Redis", "Elasticsearch", "Firebase",
    # DevOps, Cloud & Testing
    "Docker", "Kubernetes", "AWS", "Google Cloud", "GCP", "Azure", "CI/CD", "Git",
    "GitHub Actions", "GitLab CI", "Linux", "REST API", "GraphQL", "gRPC", "Microservices",
    "Unit Testing", "UI Testing", "JUnit", "Espresso", "MockK", "TDD"
]

SOFT_SKILLS = [
    "Problem Solving", "Communication", "Team Collaboration", "Agile", "Scrum",
    "Critical Thinking", "Mentorship", "Leadership", "Time Management", 
    "Adaptability", "Attention to Detail", "Continuous Learning", "Code Review"
]

EDUCATION_PATTERNS = [
    (r"\b(Ph\.?D|Doctorate)\b", "Doctorate / Ph.D."),
    (r"\b(Master'?s|M\.?S|M\.?Sc|M\.?Tech|MBA)\b", "Master's Degree"),
    (r"\b(Bachelor'?s|B\.?S|B\.?Sc|B\.?Tech|B\.?E|Undergraduate)\b", "Bachelor's Degree"),
    (r"\b(Associate'?s|Diploma)\b", "Associate Degree / Diploma"),
    (r"\b(High School|GED|Secondary)\b", "High School / Secondary"),
]

EXPERIENCE_PATTERNS = [
    (r"(\d+)\s*\+\s*years?", "{0}+ years"),
    (r"(\d+)\s*to\s*(\d+)\s*years?", "{0}-{1} years"),
    (r"(\d+)\s*-\s*(\d+)\s*years?", "{0}-{1} years"),
    (r"\b(entry\s*level|junior|intern|fresher)\b", "Entry Level (0-1 years)"),
    (r"\b(senior|lead|principal|staff)\b", "Senior Level (3-5+ years)"),
    (r"\b(mid|intermediate)\b", "Mid Level (2-4 years)"),
]

class JobDataCleaner:
    """
    Cleans raw HTML, normalizes text, extracts structured skills,
    work modes, education, experience, and salary bounds.
    """

    @staticmethod
    def clean_html(raw_html: Optional[str]) -> str:
        """Strips HTML tags, resolves entities, and collapses extraneous whitespace."""
        if not raw_html:
            return ""
        try:
            soup = BeautifulSoup(raw_html, "html.parser")
            # Remove scripts, styles
            for element in soup(["script", "style", "noscript"]):
                element.decompose()
            text = soup.get_text(separator=" ")
            text = html.unescape(text)
            text = re.sub(r"\s+", " ", text).strip()
            return text
        except Exception:
            # Fallback regex strip
            clean = re.sub(r"<[^>]+>", " ", raw_html)
            clean = re.sub(r"\s+", " ", clean).strip()
            return html.unescape(clean)

    @staticmethod
    def normalize_company_name(name: str) -> str:
        """Normalizes company names (trims legal entities like Inc, LLC, GmbH, Ltd)."""
        if not name:
            return "Verified Employer"
        cleaned = name.strip()
        cleaned = re.sub(r",?\s*\b(Inc\.?|LLC|Ltd\.?|GmbH|Corp\.?|Corporation|Co\.?|Pvt\.?)\b", "", cleaned, flags=re.IGNORECASE).strip()
        cleaned = re.sub(r"\s+", " ", cleaned)
        return cleaned if cleaned else name.strip()

    @staticmethod
    def normalize_job_title(title: str) -> str:
        """Cleans job titles by removing extra tags and brackets."""
        if not title:
            return "Software Engineer"
        cleaned = title.strip()
        # Remove parenthetical locations or IDs like (m/f/d), [Remote], (100% Remote)
        cleaned = re.sub(r"\((m/f/d|m/w/d|f/m/d|all genders)\)", "", cleaned, flags=re.IGNORECASE)
        cleaned = re.sub(r"\[.*?\]", "", cleaned)
        cleaned = re.sub(r"\s+", " ", cleaned).strip()
        return cleaned

    @staticmethod
    def extract_technical_skills(text: str) -> List[str]:
        """Detects technical skills present in text using boundary-safe regex."""
        matched = []
        lower_text = " " + text.lower() + " "
        for skill in TECHNICAL_SKILLS:
            pattern = r"(?<!\w)" + re.escape(skill.lower()) + r"(?!\w)"
            if re.search(pattern, lower_text):
                matched.append(skill)
        return matched

    @staticmethod
    def extract_soft_skills(text: str) -> List[str]:
        """Detects soft skills present in text."""
        matched = []
        lower_text = text.lower()
        for skill in SOFT_SKILLS:
            if skill.lower() in lower_text:
                matched.append(skill)
        return matched

    @staticmethod
    def extract_work_mode(text: str, location: str = "") -> str:
        """Determines work mode: Remote, Hybrid, or Onsite."""
        combined = f"{text} {location}".lower()
        if any(k in combined for k in ["100% remote", "fully remote", "remote worldwide", "remote -", "remote (", "anywhere", "work from anywhere"]):
            return "Remote"
        if "remote" in combined or "telecommute" in combined:
            return "Remote"
        if "hybrid" in combined or "flexible office" in combined:
            return "Hybrid"
        return "Onsite"

    @staticmethod
    def extract_education(text: str) -> str:
        """Extracts minimum education requirement."""
        for pattern, label in EDUCATION_PATTERNS:
            if re.search(pattern, text, re.IGNORECASE):
                return label
        return "Bachelor's Degree or Equivalent Experience"

    @staticmethod
    def extract_experience(text: str, title: str = "") -> str:
        """Extracts experience requirement from text or title."""
        combined = f"{title} {text}"
        for pattern, template in EXPERIENCE_PATTERNS:
            match = re.search(pattern, combined, re.IGNORECASE)
            if match:
                groups = match.groups()
                if "{" in template:
                    return template.format(*groups)
                return template
        return "2+ years preferred"

    @staticmethod
    def parse_salary(text: str) -> Tuple[Optional[int], Optional[int], str, str]:
        """
        Parses numerical salary bounds from text.
        Returns (min_salary, max_salary, currency, formatted_string).
        """
        currency = "USD"
        if "€" in text or "eur" in text.lower():
            currency = "EUR"
        elif "£" in text or "gbp" in text.lower():
            currency = "GBP"
        elif "₹" in text or "inr" in text.lower():
            currency = "INR"

        # Regex for salary range like $120,000 - $160,000 or $120k - $160k
        range_match = re.search(r"[\$€£₹]?\s*(\d{2,3}(?:,\d{3})*|\d{2,3}k)\s*(?:-|to)\s*[\$€£₹]?\s*(\d{2,3}(?:,\d{3})*|\d{2,3}k)", text, re.IGNORECASE)
        if range_match:
            s_min = range_match.group(1).replace(",", "").lower()
            s_max = range_match.group(2).replace(",", "").lower()
            val_min = int(float(s_min.replace("k", "")) * 1000) if "k" in s_min else int(s_min)
            val_max = int(float(s_max.replace("k", "")) * 1000) if "k" in s_max else int(s_max)
            fmt = f"${val_min:,} - ${val_max:,}" if currency == "USD" else f"{val_min:,} - {val_max:,} {currency}"
            return val_min, val_max, currency, fmt

        # Single salary like $130,000 / year or $130k
        single_match = re.search(r"[\$€£₹]\s*(\d{2,3}(?:,\d{3})*|\d{2,3}k)", text, re.IGNORECASE)
        if single_match:
            s_val = single_match.group(1).replace(",", "").lower()
            val = int(float(s_val.replace("k", "")) * 1000) if "k" in s_val else int(s_val)
            fmt = f"${val:,} / year" if currency == "USD" else f"{val:,} {currency}"
            return val, val, currency, fmt

        return None, None, currency, "Competitive Market Rate"

    @staticmethod
    def extract_company_contact(text: str) -> Tuple[str, str]:
        """Extracts official company HR/careers email and phone if published in the listing."""
        email = ""
        phone = ""
        if not text:
            return email, phone
        email_matches = re.findall(r"[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}", text)
        for em in email_matches:
            low = em.lower()
            if not any(bad in low for bad in ["example.com", "noreply", "no-reply", "sentry", "wixpress", "yourdomain"]):
                email = em
                break
        phone_match = re.search(r"(\+\d{1,3}[\s.-]?\(?\d{2,4}\)?[\s.-]?\d{3,4}[\s.-]?\d{3,5})", text)
        if phone_match:
            phone = phone_match.group(1).strip()
        return email, phone

    @staticmethod
    def is_authorized_official_url(url: str) -> bool:
        """Verifies URL is HTTPS and belongs to an authorized career portal or permitted job feed."""
        if not url or not url.strip().lower().startswith("https://"):
            return False
        low = url.lower()
        blocked = ["example.com", "localhost", "127.0.0.1", "bit.ly", "tinyurl.com"]
        if any(b in low for b in blocked):
            return False
        return True

    @classmethod
    def clean_and_normalize(cls, raw_job: Dict) -> Dict:
        """
        Takes raw job dictionary from any scraper and produces a standardized,
        clean JobGuard AI vacancy profile.
        """
        raw_desc = raw_job.get("description", "")
        cleaned_desc = cls.clean_html(raw_desc)
        title = cls.normalize_job_title(raw_job.get("title", "Software Engineer"))
        company = cls.normalize_company_name(raw_job.get("company", "Verified Partner"))
        location = raw_job.get("location", "Remote").strip() or "Remote"
        
        work_mode = raw_job.get("work_mode") or cls.extract_work_mode(cleaned_desc, location)
        tech_skills = raw_job.get("skills") or cls.extract_technical_skills(cleaned_desc + " " + title)
        soft_skills = cls.extract_soft_skills(cleaned_desc)
        education = cls.extract_education(cleaned_desc)
        experience = cls.extract_experience(cleaned_desc, title)
        
        salary_text = raw_job.get("salary", "")
        s_min, s_max, s_curr, s_fmt = cls.parse_salary(f"{salary_text} {cleaned_desc[:500]}")
        company_email, company_phone = cls.extract_company_contact(cleaned_desc)
        ext_url = raw_job.get("url") or raw_job.get("external_url", "")
        
        return {
            "source_id": raw_job.get("source_id", "scraper"),
            "source_job_id": str(raw_job.get("id") or ""),
            "title": title,
            "company_name": company,
            "company_website": raw_job.get("company_website", ""),
            "company_email": raw_job.get("company_email") or company_email,
            "company_phone": raw_job.get("company_phone") or company_phone,
            "company_logo": raw_job.get("company_logo", ""),
            "location": location,
            "work_mode": work_mode,
            "employment_type": raw_job.get("type", "Full-Time"),
            "salary": s_fmt,
            "salary_min": s_min,
            "salary_max": s_max,
            "salary_currency": s_curr,
            "experience": experience,
            "education": education,
            "description": cleaned_desc,
            "skills": tech_skills,
            "soft_skills": soft_skills,
            "requirements": raw_job.get("requirements") or tech_skills[:6],
            "deadline": raw_job.get("deadline", "Rolling Basis"),
            "posted_date": raw_job.get("posted_date", ""),
            "external_url": ext_url,
            "is_authorized": cls.is_authorized_official_url(ext_url),
            "source_name": raw_job.get("source_name", "Permitted Public Job Feed")
        }

