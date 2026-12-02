"""
JobGuard AI - Job Matcher Module
Calculates candidate-to-job compatibility based on skill overlap, experience,
and dense semantic TF-IDF vector similarity via scikit-learn.
Prepared for future sentence-transformers/all-MiniLM-L6-v2 embeddings.
"""

from typing import List, Optional, Dict, Any
from pydantic import BaseModel, Field

# Check if scikit-learn is available for semantic cosine vector calculation
try:
    from sklearn.feature_extraction.text import TfidfVectorizer
    from sklearn.metrics.pairwise import cosine_similarity
    SKLEARN_AVAILABLE = True
except ImportError:
    SKLEARN_AVAILABLE = False


class JobRequirement(BaseModel):
    job_id: Optional[str] = None
    title: str
    company: Optional[str] = "Company"
    required_skills: List[str] = Field(default_factory=list)
    preferred_skills: List[str] = Field(default_factory=list)
    experience_years_required: Optional[float] = 0.0
    description: Optional[str] = ""


class CandidateProfile(BaseModel):
    candidate_id: Optional[str] = None
    candidate_name: Optional[str] = "Candidate"
    skills: List[str] = Field(default_factory=list)
    experience_years: Optional[float] = 0.0
    resume_text: Optional[str] = ""


class MatchBreakdown(BaseModel):
    required_skills_weight: float = 0.50
    preferred_skills_weight: float = 0.20
    experience_weight: float = 0.15
    semantic_similarity_weight: float = 0.15
    required_match_percentage: float = 0.0
    preferred_match_percentage: float = 0.0
    experience_match_percentage: float = 0.0
    semantic_similarity_percentage: float = 0.0


class JobMatchResult(BaseModel):
    job_title: str
    company: str
    overall_match_score: int
    match_level: str  # "High", "Moderate", "Low"
    matched_skills: List[str]
    missing_required_skills: List[str]
    missing_preferred_skills: List[str]
    breakdown: MatchBreakdown
    matching_algorithm: str = "hybrid_skill_semantic_tfidf_v2"
    semantic_similarity_ready: bool = True
    ai_recommendation: str


class JobMatcher:
    """
    Computes deterministic skill alignments and semantic vector similarity
    between candidate profiles and job requirements.
    """

    @classmethod
    def normalize_skill(cls, skill: str) -> str:
        return skill.strip().lower()

    @classmethod
    def compute_semantic_similarity(cls, candidate_text: str, job_text: str) -> float:
        """Computes TF-IDF cosine similarity between candidate corpus and job requirements."""
        if not SKLEARN_AVAILABLE:
            return 50.0  # Baseline neutral score

        c_text = candidate_text.strip()
        j_text = job_text.strip()

        if not c_text or not j_text:
            return 0.0

        try:
            vectorizer = TfidfVectorizer(stop_words="english", max_features=5000, ngram_range=(1, 2))
            tfidf_matrix = vectorizer.fit_transform([c_text, j_text])
            similarity = cosine_similarity(tfidf_matrix[0:1], tfidf_matrix[1:2])[0][0]
            # Convert cosine range [-1, 1] to percentage [0, 100]
            pct = max(0.0, min(100.0, float(similarity) * 100.0))
            return round(pct, 1)
        except Exception:
            return 50.0

    @classmethod
    def match(
        cls,
        candidate: CandidateProfile,
        job: JobRequirement
    ) -> JobMatchResult:
        candidate_skills_norm = {cls.normalize_skill(s): s for s in candidate.skills}

        # 1. Check Required Skills
        matched_required: List[str] = []
        missing_required: List[str] = []

        for req in job.required_skills:
            norm = cls.normalize_skill(req)
            if norm in candidate_skills_norm:
                matched_required.append(candidate_skills_norm[norm])
            else:
                missing_required.append(req)

        req_score = 100.0
        if job.required_skills:
            req_score = (len(matched_required) / len(job.required_skills)) * 100.0

        # 2. Check Preferred Skills
        matched_preferred: List[str] = []
        missing_preferred: List[str] = []

        for pref in job.preferred_skills:
            norm = cls.normalize_skill(pref)
            if norm in candidate_skills_norm:
                matched_preferred.append(candidate_skills_norm[norm])
            else:
                missing_preferred.append(pref)

        pref_score = 100.0
        if job.preferred_skills:
            pref_score = (len(matched_preferred) / len(job.preferred_skills)) * 100.0

        # 3. Experience Match
        exp_score = 100.0
        req_exp = job.experience_years_required or 0.0
        cand_exp = candidate.experience_years or 0.0
        if req_exp > 0:
            exp_score = min(100.0, (cand_exp / req_exp) * 100.0)

        # 4. Semantic Vector Similarity
        candidate_corpus = (
            f"{' '.join(candidate.skills)} {candidate.resume_text or ''}".strip()
        )
        job_corpus = (
            f"{job.title} {' '.join(job.required_skills)} {' '.join(job.preferred_skills)} {job.description or ''}".strip()
        )
        semantic_score = cls.compute_semantic_similarity(candidate_corpus, job_corpus)

        # Weighted calculation
        # If no description or candidate text is present, fallback to pure skill weighting
        if not candidate.resume_text and not job.description:
            breakdown = MatchBreakdown(
                required_skills_weight=0.65,
                preferred_skills_weight=0.20,
                experience_weight=0.15,
                semantic_similarity_weight=0.0,
                required_match_percentage=round(req_score, 1),
                preferred_match_percentage=round(pref_score, 1),
                experience_match_percentage=round(exp_score, 1),
                semantic_similarity_percentage=round(semantic_score, 1)
            )
            overall = (
                (breakdown.required_match_percentage * breakdown.required_skills_weight) +
                (breakdown.preferred_match_percentage * breakdown.preferred_skills_weight) +
                (breakdown.experience_match_percentage * breakdown.experience_weight)
            )
        else:
            breakdown = MatchBreakdown(
                required_skills_weight=0.50,
                preferred_skills_weight=0.20,
                experience_weight=0.15,
                semantic_similarity_weight=0.15,
                required_match_percentage=round(req_score, 1),
                preferred_match_percentage=round(pref_score, 1),
                experience_match_percentage=round(exp_score, 1),
                semantic_similarity_percentage=round(semantic_score, 1)
            )
            overall = (
                (breakdown.required_match_percentage * breakdown.required_skills_weight) +
                (breakdown.preferred_match_percentage * breakdown.preferred_skills_weight) +
                (breakdown.experience_match_percentage * breakdown.experience_weight) +
                (breakdown.semantic_similarity_percentage * breakdown.semantic_similarity_weight)
            )

        overall_rounded = int(round(overall))

        # Classify Match Level
        if overall_rounded >= 75:
            match_level = "High"
            ai_recommendation = "Strong candidate profile. High probability of screening pass."
        elif overall_rounded >= 50:
            match_level = "Moderate"
            ai_recommendation = "Good foundational fit. Focus on bridging missing required skills."
        else:
            match_level = "Low"
            ai_recommendation = "Significant skill gaps identified. Consider learning roadmap before applying."

        # Deduplicate matched skills
        all_matched = sorted(list(set(matched_required + matched_preferred)))

        return JobMatchResult(
            job_title=job.title,
            company=job.company or "Company",
            overall_match_score=overall_rounded,
            match_level=match_level,
            matched_skills=all_matched,
            missing_required_skills=missing_required,
            missing_preferred_skills=missing_preferred,
            breakdown=breakdown,
            matching_algorithm="hybrid_skill_semantic_tfidf_v2",
            semantic_similarity_ready=True,
            ai_recommendation=ai_recommendation
        )
