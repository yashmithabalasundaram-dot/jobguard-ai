
























































"""
JobGuard AI - Career Assistant Module
Provides interview preparation questions, salary benchmark intelligence,
and career coaching guidance.
Provides a clean interface prepared for Phase 5 integration with Qwen/Qwen2.5-1.5B-Instruct.
"""

from typing import List, Optional, Dict, Any
from pydantic import BaseModel, Field


class CareerAdviceRequest(BaseModel):
    user_query: str
    target_role: Optional[str] = "Software Engineer"
    skills: List[str] = Field(default_factory=list)
    experience_level: Optional[str] = "Entry / Mid"  # Entry, Mid, Senior


class CareerAdviceResponse(BaseModel):
    query: str
    target_role: str
    advice: str
    action_items: List[str]
    suggested_interview_questions: List[str]
    salary_range_indication: str
    generation_engine: str = "curated_knowledge_base_v1"
    ready_for_llm: str = "Qwen/Qwen2.5-1.5B-Instruct"


class CareerAssistant:
    """
    Delivers structured career coaching and interview preparation.
    Serves curated domain knowledge with drop-in readiness for local generative LLMs.
    """

    ROLE_SALARY_BENCHMARKS = {
        "android": "$85,000 - $145,000 (US) / ₹8 - 25 LPA (India)",
        "mobile": "$80,000 - $140,000 (US) / ₹7 - 22 LPA (India)",
        "python": "$90,000 - $155,000 (US) / ₹8 - 28 LPA (India)",
        "ai": "$110,000 - $185,000 (US) / ₹12 - 35 LPA (India)",
        "ml": "$110,000 - $180,000 (US) / ₹12 - 35 LPA (India)",
        "frontend": "$75,000 - $130,000 (US) / ₹6 - 20 LPA (India)",
        "backend": "$85,000 - $150,000 (US) / ₹8 - 25 LPA (India)",
        "fullstack": "$90,000 - $155,000 (US) / ₹9 - 26 LPA (India)"
    }

    @classmethod
    def get_salary_benchmark(cls, role: str) -> str:
        role_lower = role.lower()
        for key, val in cls.ROLE_SALARY_BENCHMARKS.items():
            if key in role_lower:
                return val
        return "$80,000 - $140,000 (Global Market Estimate)"

    @classmethod
    def provide_guidance(cls, req: CareerAdviceRequest) -> CareerAdviceResponse:
        role = req.target_role or "Software Engineer"
        salary = cls.get_salary_benchmark(role)

        # Baseline interview questions based on role
        interview_q = [
            f"Explain a challenging technical obstacle you solved when working on a {role} project.",
            "How do you approach system performance optimization and memory efficiency in your applications?",
            "Describe your workflow for writing automated unit tests and conducting peer code reviews."
        ]

        if "android" in role.lower():
            interview_q.append("How does Jetpack Compose state hoisting work, and how do you avoid recomposition bottlenecks?")
            interview_q.append("What is the difference between StateFlow and SharedFlow in Kotlin Coroutines?")
        elif "python" in role.lower() or "backend" in role.lower():
            interview_q.append("Explain the async/await event loop in modern Python frameworks like FastAPI.")
            interview_q.append("How do you design database schema indexes to minimize query latency on high-volume tables?")

        action_items = [
            f"Align your resume headline and bullet points with verified requirements for '{role}'.",
            "Quantify impact with numbers (e.g. users served, latency reduction, throughput improvements).",
            "Build or polish at least one end-to-end production-quality portfolio project hosted on GitHub.",
            "Practice live coding exercises covering core data structures and algorithmic efficiency."
        ]

        advice = (
            f"For candidates pursuing a '{role}' position ({req.experience_level} level), companies look for "
            "strong fundamental architecture skills, clean code conventions, and practical domain execution. "
            f"With your background in {', '.join(req.skills) if req.skills else 'software development'}, "
            "highlighting concrete measurable outcomes on your resume is key to passing automated ATS filters."
        )

        return CareerAdviceResponse(
            query=req.user_query,
            target_role=role,
            advice=advice,
            action_items=action_items,
            suggested_interview_questions=interview_q,
            salary_range_indication=salary,
            generation_engine="curated_knowledge_base_v1",
            ready_for_llm="Qwen/Qwen2.5-1.5B-Instruct"
        )
