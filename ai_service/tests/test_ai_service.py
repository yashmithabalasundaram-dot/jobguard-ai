"""
JobGuard AI - Automated Microservice & Module Tests
Validates core endpoints, error handling, security constraints,
document parsing, skill extraction, and career recommendations.
"""

import os
import io
import pytest
from fastapi.testclient import TestClient

from app.main import app
from app.resume_parser import ResumeParser
from app.skill_extractor import default_skill_extractor
from app.job_matcher import JobMatcher, JobRequirement, CandidateProfile
from app.resume_analyzer import ResumeAnalyzer
from app.career_assistant import CareerAssistant, CareerAdviceRequest
from app.learning_recommender import LearningRecommender, LearningRoadmapRequest

client = TestClient(app)

# ---------------------------------------------------------------------------
# Core Endpoint Tests (Phase 2 & Phase 7)
# ---------------------------------------------------------------------------

def test_root_endpoint():
    response = client.get("/")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "online"
    assert "JobGuard AI" in data["service"]
    assert "documentation" in data
    assert data["documentation"] == "/docs"

def test_health_endpoint():
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "healthy"
    assert "python_version" in data
    assert data["dependencies"]["fastapi"] is True
    assert data["dependencies"]["pypdf"] is True

def test_ai_features_endpoint():
    response = client.get("/ai/features")
    assert response.status_code == 200
    data = response.json()
    assert "active_features" in data
    assert "future_integrations_phase_5" in data
    feature_ids = [f["id"] for f in data["active_features"]]
    assert "feat_resume_parser" in feature_ids
    assert "feat_skill_extractor" in feature_ids
    assert "feat_job_matcher" in feature_ids
    assert "feat_resume_analyzer" in feature_ids

    # Verify Phase 5 models are listed as planned
    models = [m["model"] for m in data["future_integrations_phase_5"]]
    assert "sentence-transformers/all-MiniLM-L6-v2" in models
    assert "Qwen/Qwen2.5-1.5B-Instruct" in models

def test_docs_endpoint():
    response = client.get("/docs")
    assert response.status_code == 200
    assert "swagger" in response.text.lower() or "openapi" in response.text.lower()

def test_invalid_endpoint_returns_404():
    response = client.get("/non_existent_endpoint")
    assert response.status_code == 404
    data = response.json()
    assert data["success"] is False
    assert data["status"] == 404

def test_invalid_payload_returns_422():
    # Sending empty body to an endpoint requiring text
    response = client.post("/ai/skills/extract", json={})
    assert response.status_code == 422

# ---------------------------------------------------------------------------
# Module Logic Tests (Phase 4 & Phase 6)
# ---------------------------------------------------------------------------

def test_resume_parser_txt():
    sample_text = b"Experienced Android Developer skilled in Kotlin, Jetpack Compose, and Room DB."
    result = ResumeParser.parse_file_bytes(sample_text, "resume.txt")
    assert result.success is True
    assert result.file_type == "txt"
    assert "Kotlin" in result.raw_text
    assert result.word_count > 5

def test_resume_parser_empty_file():
    result = ResumeParser.parse_file_bytes(b"", "empty.pdf")
    assert result.success is False
    assert "empty" in result.error.lower()

def test_resume_parser_unsupported_format():
    response = client.post(
        "/ai/resume/parse",
        files={"file": ("malicious_payload.exe", b"\x4d\x5a\x90\x00", "application/octet-stream")}
    )
    assert response.status_code == 415
    assert "unsupported" in response.json()["error"].lower()

def test_skill_extractor_accuracy_no_hallucination():
    sample_resume = """
    Software Engineer with 4 years of experience.
    Proficient in Python, Kotlin, and Docker.
    Built scalable REST APIs using FastAPI and stored persistent records in MySQL.
    Familiar with Git and Linux systems.
    """
    res = default_skill_extractor.extract_skills(sample_resume)
    assert res.total_skills_found >= 5
    assert "Python" in res.extracted_skills
    assert "Kotlin" in res.extracted_skills
    assert "FastAPI" in res.extracted_skills
    assert "Docker" in res.extracted_skills
    assert "MySQL" in res.extracted_skills

    # Crucial requirement: Must NOT invent skills that are absent!
    assert "Rust" not in res.extracted_skills
    assert "Flutter" not in res.extracted_skills
    assert "Swift" not in res.extracted_skills
    assert "Ruby" not in res.extracted_skills

def test_job_matcher_scoring():
    candidate = CandidateProfile(
        skills=["Kotlin", "Android SDK", "Jetpack Compose", "Room DB", "Git"],
        experience_years=3.0
    )
    job = JobRequirement(
        title="Senior Android Engineer",
        company="Canonical",
        required_skills=["Kotlin", "Jetpack Compose", "Android SDK"],
        preferred_skills=["Room DB", "Docker"],
        experience_years_required=3.0
    )
    result = JobMatcher.match(candidate, job)
    assert result.overall_match_score >= 80
    assert result.match_level == "High"
    assert "Kotlin" in result.matched_skills
    assert "Jetpack Compose" in result.matched_skills
    assert len(result.missing_required_skills) == 0
    assert "Docker" in result.missing_preferred_skills

def test_resume_analyzer_structure_and_ats():
    sample_resume = """
    Jane Doe
    jane.doe@example.com | (555) 123-4567 | San Francisco, CA

    Education:
    Bachelor of Science in Computer Science, State University, 2022

    Technical Skills:
    Python, FastAPI, Docker, PostgreSQL, Redis, Git, Linux, Unit Testing

    Professional Experience:
    Software Engineer at TechCorp (2022 - Present)
    - Developed microservices serving 50,000 active daily users with 99.9% uptime.
    - Improved API response time by 45% by caching frequently accessed records in Redis.
    - Automated CI/CD deployment pipelines using Docker.

    Key Projects:
    - Built JobGuard AI resume verification platform with 95% classification accuracy.
    """
    result = ResumeAnalyzer.analyze(sample_resume)
    assert result.overall_score >= 80
    assert result.detected_sections.has_contact_info is True
    assert result.detected_sections.has_education is True
    assert result.detected_sections.has_experience is True
    assert result.has_quantifiable_metrics is True
    assert result.ats_readiness == "Ready"
    assert len(result.strengths) >= 3

def test_career_assistant_guidance():
    req = CareerAdviceRequest(
        user_query="How do I prepare for Android interviews?",
        target_role="Android Developer",
        skills=["Kotlin", "Jetpack Compose"]
    )
    res = CareerAssistant.provide_guidance(req)
    assert "Android Developer" in res.target_role
    assert len(res.suggested_interview_questions) >= 3
    assert len(res.action_items) >= 2
    assert "$" in res.salary_range_indication or "LPA" in res.salary_range_indication

def test_learning_recommender():
    req = LearningRoadmapRequest(
        target_role="Fullstack Android & Python Developer",
        missing_skills=["Kotlin", "FastAPI", "Docker"]
    )
    res = LearningRecommender.recommend(req)
    assert res.skill_gap_count == 3
    assert len(res.weekly_study_plan) == 4
    course_skills = [c.skill for c in res.recommended_courses]
    assert "Kotlin" in course_skills
    assert "FastAPI" in course_skills
    assert "Docker" in course_skills
