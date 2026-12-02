"""
JobGuard AI - Resume Analyzer Module
Identifies sections (Education, Skills, Experience, Projects), assesses ATS compliance,
calculates completeness metrics, and generates actionable improvement recommendations.
Prepared for future deep reasoning with Qwen/Qwen2.5-1.5B-Instruct.
"""

import re
from typing import List, Dict, Optional, Any
from pydantic import BaseModel, Field
from app.skill_extractor import default_skill_extractor


class SectionPresence(BaseModel):
    has_contact_info: bool = False
    has_education: bool = False
    has_experience: bool = False
    has_skills: bool = False
    has_projects: bool = False
    has_certifications: bool = False


class ResumeAnalysisResult(BaseModel):
    overall_score: int
    detected_sections: SectionPresence
    extracted_skills_count: int
    extracted_skills: List[str]
    has_quantifiable_metrics: bool
    word_count: int
    strengths: List[str]
    improvement_suggestions: List[str]
    ats_readiness: str  # "Ready", "Needs Review", "Poor"
    analysis_engine: str = "heuristic_structural_v1"
    llm_enhancement_ready: bool = False


class ResumeAnalyzer:
    """
    Parses structural sections, evaluates ATS compatibility,
    and surfaces contextual career guidance feedback.
    """

    # Section header indicators
    EDU_PATTERNS = [r"\beducation\b", r"\bacademics?\b", r"\bdegree\b", r"\buniversity\b", r"\bcollege\b", r"\bb\.?tech\b", r"\bb\.?sc\b"]
    EXP_PATTERNS = [r"\bexperience\b", r"\bwork history\b", r"\bemployment\b", r"\bprofessional background\b", r"\binternship\b"]
    PROJ_PATTERNS = [r"\bprojects?\b", r"\bkey projects?\b", r"\btechnical projects?\b", r"\bpersonal projects?\b"]
    SKILL_PATTERNS = [r"\bskills?\b", r"\btechnical skills?\b", r"\bcore competencies\b", r"\bproficiencies\b", r"\btechnologies\b"]
    CERT_PATTERNS = [r"\bcertificat(ions?|es?)\b", r"\blicenses?\b", r"\baccreditation\b"]

    # Contact indicators
    EMAIL_PATTERN = re.compile(r"[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}")
    PHONE_PATTERN = re.compile(r"(?:\+?\d{1,3}[-.\s]?)?\(?\d{3}\)?[-.\s]?\d{3}[-.\s]?\d{4}")

    # Quantifiable metrics & business numbers (e.g. 99.9%, 45%, $50k, 50,000 users, 40ms)
    METRICS_PATTERN = re.compile(
        r"(\d+(?:\.\d+)?%|\$\d+(?:,\d{3})*|\b\d+(?:,\d{3})*\s*(?:ms|seconds|x|users|clients|percent|downloads|stars|requests)\b)",
        re.IGNORECASE
    )

    @classmethod
    def _check_presence(cls, patterns: List[str], text: str) -> bool:
        lower = text.lower()
        return any(re.search(p, lower) for p in patterns)

    @classmethod
    def analyze(cls, raw_text: str) -> ResumeAnalysisResult:
        if not raw_text or not raw_text.strip():
            return ResumeAnalysisResult(
                overall_score=0,
                detected_sections=SectionPresence(),
                extracted_skills_count=0,
                extracted_skills=[],
                has_quantifiable_metrics=False,
                word_count=0,
                strengths=[],
                improvement_suggestions=["Resume text is empty. Please upload a readable PDF, DOCX, or text file."],
                ats_readiness="Poor"
            )

        words = len(raw_text.split())
        has_email = bool(cls.EMAIL_PATTERN.search(raw_text))
        has_phone = bool(cls.PHONE_PATTERN.search(raw_text))
        has_contact = has_email or has_phone

        has_edu = cls._check_presence(cls.EDU_PATTERNS, raw_text)
        has_exp = cls._check_presence(cls.EXP_PATTERNS, raw_text)
        has_proj = cls._check_presence(cls.PROJ_PATTERNS, raw_text)
        has_skills_section = cls._check_presence(cls.SKILL_PATTERNS, raw_text)
        has_cert = cls._check_presence(cls.CERT_PATTERNS, raw_text)

        sections = SectionPresence(
            has_contact_info=has_contact,
            has_education=has_edu,
            has_experience=has_exp,
            has_skills=has_skills_section,
            has_projects=has_proj,
            has_certifications=has_cert
        )

        # Extract verified skills
        skills_res = default_skill_extractor.extract_skills(raw_text)
        extracted_skills = skills_res.extracted_skills

        # Check for measurable achievements
        has_metrics = bool(cls.METRICS_PATTERN.search(raw_text))

        # Scoring heuristics
        score = 0
        strengths = []
        suggestions = []

        # 1. Contact Info (15 pts)
        if has_contact:
            score += 15
            strengths.append("Clear contact details found (email/phone).")
        else:
            suggestions.append("Add clear contact information (professional email and phone number).")

        # 2. Education (15 pts)
        if has_edu:
            score += 15
            strengths.append("Education section detected.")
        else:
            suggestions.append("Include an Education section with your degree, institution, and year.")

        # 3. Experience or Projects (25 pts)
        if has_exp and has_proj:
            score += 25
            strengths.append("Contains both professional experience and project accomplishments.")
        elif has_exp:
            score += 20
            strengths.append("Work experience section identified.")
            suggestions.append("Consider highlighting 2-3 prominent personal or academic projects.")
        elif has_proj:
            score += 18
            strengths.append("Project portfolio section identified.")
            suggestions.append("Add work experience or relevant internship history if available.")
        else:
            suggestions.append("Add dedicated Work Experience or Project sections to demonstrate practical capability.")

        # 4. Technical Skills (25 pts)
        skill_count = len(extracted_skills)
        if skill_count >= 8:
            score += 25
            strengths.append(f"Strong skill density: {skill_count} verified industry skills detected.")
        elif skill_count >= 4:
            score += 18
            strengths.append(f"Moderate skill density ({skill_count} skills).")
            suggestions.append("Expand on core technologies, frameworks, and database proficiencies.")
        elif skill_count >= 1:
            score += 10
            suggestions.append("Incorporate more industry-standard keywords and technical competencies.")
        else:
            suggestions.append("No recognized technical skills found. Create an explicit Skills section.")

        # 5. Quantifiable Metrics & ATS formatting (20 pts)
        if has_metrics:
            score += 15
            strengths.append("Uses quantifiable metrics and measurable outcomes (e.g. %, $, numbers).")
        else:
            suggestions.append("Incorporate quantifiable impact in bullet points (e.g. 'Improved speed by 30%', 'Managed team of 4').")

        if 250 <= words <= 1200:
            score += 5
            strengths.append(f"Optimal resume length ({words} words).")
        elif words < 250:
            suggestions.append("Resume appears too short (under 250 words). Provide more context on roles and projects.")
        else:
            suggestions.append("Resume may be overly verbose (over 1200 words). Aim for a concise 1-2 page format.")

        overall_score = min(100, max(10, score))

        if overall_score >= 80:
            readiness = "Ready"
        elif overall_score >= 55:
            readiness = "Needs Review"
        else:
            readiness = "Poor"

        return ResumeAnalysisResult(
            overall_score=overall_score,
            detected_sections=sections,
            extracted_skills_count=skill_count,
            extracted_skills=extracted_skills,
            has_quantifiable_metrics=has_metrics,
            word_count=words,
            strengths=strengths,
            improvement_suggestions=suggestions,
            ats_readiness=readiness,
            analysis_engine="heuristic_structural_v1",
            llm_enhancement_ready=False
        )
