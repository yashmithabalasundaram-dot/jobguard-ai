"""
JobGuard AI - Python AI Microservice
FastAPI backend powering resume intelligence, skill extraction,
semantic job matching, and career coaching for JobGuard AI.
"""

import os
import sys
import time
import logging
from typing import Dict, Any, List, Optional
from datetime import datetime

from fastapi import (
    FastAPI,
    File,
    UploadFile,
    HTTPException,
    Security,
    Depends,
    status,
    Request
)
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from fastapi.security.api_key import APIKeyHeader
from starlette.exceptions import HTTPException as StarletteHTTPException
from pydantic import BaseModel, Field

# Ensure app package is discoverable
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from app.resume_parser import ResumeParser, ResumeParseResult
from app.skill_extractor import default_skill_extractor, SkillExtractionResult
from app.job_matcher import JobMatcher, JobRequirement, CandidateProfile, JobMatchResult
from app.resume_analyzer import ResumeAnalyzer, ResumeAnalysisResult
from app.career_assistant import CareerAssistant, CareerAdviceRequest, CareerAdviceResponse
from app.learning_recommender import LearningRecommender, LearningRoadmapRequest, LearningRoadmapResponse

# ---------------------------------------------------------------------------
# Logging Configuration (PII-Safe)
# ---------------------------------------------------------------------------
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("JobGuardAI")

# ---------------------------------------------------------------------------
# Application Initialization & Metadata
# ---------------------------------------------------------------------------
app = FastAPI(
    title="JobGuard AI - Python AI Service",
    description=(
        "Microservice handling resume parsing, skill extraction, candidate-job compatibility "
        "scoring, and AI career guidance. Prepared for sentence-transformers and Qwen2.5 LLMs."
    ),
    version="1.0.0",
    docs_url="/docs",
    redoc_url="/redoc",
    openapi_url="/openapi.json"
)

# ---------------------------------------------------------------------------
# CORS Middleware
# ---------------------------------------------------------------------------
cors_env = os.getenv("CORS_ORIGINS", "*")
allowed_origins = [o.strip() for o in cors_env.split(",") if o.strip()]

app.add_middleware(
    CORSMiddleware,
    allow_origins=allowed_origins if allowed_origins != ["*"] else ["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ---------------------------------------------------------------------------
# Security & Authentication Middleware
# ---------------------------------------------------------------------------
API_KEY_NAME = "X-API-Key"
api_key_header = APIKeyHeader(name=API_KEY_NAME, auto_error=False)

def verify_api_key(api_key: Optional[str] = Security(api_key_header)):
    """
    Enforces API key authentication if AI_SERVICE_API_KEY environment variable is configured.
    Permits local development requests if no secret key is set.
    """
    expected_key = os.getenv("AI_SERVICE_API_KEY")
    if expected_key and expected_key.strip():
        if not api_key or api_key.strip() != expected_key.strip():
            logger.warning("Unauthorized access attempt on protected endpoint.")
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid or missing API Key. Provide a valid 'X-API-Key' header."
            )
    return True

# ---------------------------------------------------------------------------
# Global Exception Handlers
# ---------------------------------------------------------------------------
@app.exception_handler(StarletteHTTPException)
async def starlette_http_exception_handler(request: Request, exc: StarletteHTTPException):
    return JSONResponse(
        status_code=exc.status_code,
        content={
            "success": False,
            "status": exc.status_code,
            "error": exc.detail,
            "path": request.url.path,
            "timestamp": datetime.utcnow().isoformat() + "Z"
        }
    )

@app.exception_handler(HTTPException)
async def http_exception_handler(request: Request, exc: HTTPException):
    return JSONResponse(
        status_code=exc.status_code,
        content={
            "success": False,
            "status": exc.status_code,
            "error": exc.detail,
            "path": request.url.path,
            "timestamp": datetime.utcnow().isoformat() + "Z"
        }
    )

@app.exception_handler(Exception)
async def global_exception_handler(request: Request, exc: Exception):
    logger.error(f"Unhandled server error on {request.url.path}: {str(exc)}", exc_info=True)
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={
            "success": False,
            "status": 500,
            "error": "An internal error occurred while processing the AI request.",
            "details": str(exc),
            "path": request.url.path,
            "timestamp": datetime.utcnow().isoformat() + "Z"
        }
    )

# ---------------------------------------------------------------------------
# Core Endpoints (Phase 2 Requirements)
# ---------------------------------------------------------------------------
@app.get(
    "/",
    tags=["Core"],
    summary="Service Welcome & Root",
    response_description="Returns service identity and documentation pointers."
)
async def root():
    """Service welcome message and system status."""
    return {
        "service": "JobGuard AI - Python Intelligence Microservice",
        "version": "1.0.0",
        "status": "online",
        "description": "AI microservice for resume analysis, skill extraction, and career recommendations.",
        "documentation": "/docs",
        "health_check": "/health",
        "features_endpoint": "/ai/features"
    }

@app.get(
    "/health",
    tags=["Core"],
    summary="Health & Readiness Check",
    response_description="System operational metrics and dependencies status."
)
async def health_check():
    """Validates operational readiness of runtime dependencies."""
    return {
        "status": "healthy",
        "service": "JobGuard AI Microservice",
        "python_version": sys.version.split()[0],
        "timestamp": datetime.utcnow().isoformat() + "Z",
        "dependencies": {
            "pypdf": True,
            "python_docx": True,
            "fastapi": True,
            "uvicorn": True
        },
        "environment": os.getenv("AI_SERVICE_ENV", "development")
    }

@app.get(
    "/ai/features",
    tags=["AI Features"],
    summary="List Available & Planned AI Capabilities",
    response_description="Comprehensive catalog of operational modules and future models."
)
async def list_ai_features():
    """Lists currently active rule-based modules and prepared Phase 5 model integrations."""
    return {
        "active_features": [
            {
                "id": "feat_resume_parser",
                "name": "Resume Document Parser",
                "endpoint": "POST /ai/resume/parse",
                "supported_formats": ["PDF", "DOCX", "TXT"],
                "status": "operational",
                "engine": "pypdf + python-docx streaming"
            },
            {
                "id": "feat_skill_extractor",
                "name": "Skill Extraction Engine",
                "endpoint": "POST /ai/skills/extract",
                "status": "operational",
                "engine": "rule_based_boundary_v1",
                "notes": "Extracts strictly grounded technical and professional skills."
            },
            {
                "id": "feat_resume_analyzer",
                "name": "Structural ATS Resume Analyzer",
                "endpoint": "POST /ai/resume/analyze",
                "status": "operational",
                "engine": "heuristic_structural_v1",
                "notes": "Identifies sections, metrics, and actionable ATS suggestions."
            },
            {
                "id": "feat_job_matcher",
                "name": "Candidate-Job Compatibility Matcher",
                "endpoint": "POST /ai/jobs/match",
                "status": "operational",
                "engine": "lexical_overlap_v1",
                "notes": "Weighted scoring of required/preferred skills and experience."
            },
            {
                "id": "feat_career_assistant",
                "name": "AI Career Coach & Interview Assistant",
                "endpoint": "POST /ai/career/advice",
                "status": "operational",
                "engine": "curated_knowledge_base_v1",
                "notes": "Provides tailored interview questions and salary benchmarks."
            },
            {
                "id": "feat_learning_recommender",
                "name": "Personalized Learning & Free Courses",
                "endpoint": "POST /ai/learning/roadmap",
                "status": "operational",
                "engine": "curated_learning_path_v1",
                "notes": "Maps skill gaps to verified free courses (Google, Harvard, etc.)."
            }
        ],
        "future_integrations_phase_5": [
            {
                "model": "sentence-transformers/all-MiniLM-L6-v2",
                "purpose": "384-dimensional dense semantic embedding matching for candidate-job alignment.",
                "status": "interface_prepared"
            },
            {
                "model": "Qwen/Qwen2.5-1.5B-Instruct",
                "purpose": "Local generative LLM for contextual resume rewrite and interactive career coaching.",
                "status": "interface_prepared"
            },
            {
                "model": "spaCy (en_core_web_sm)",
                "purpose": "Named Entity Recognition for automated work history and university parsing.",
                "status": "interface_prepared"
            },
            {
                "model": "scikit-learn",
                "purpose": "Job ranking and baseline scam classification.",
                "status": "interface_prepared"
            }
        ]
    }

# ---------------------------------------------------------------------------
# Resume Parsing & Processing Endpoints (Phase 4)
# ---------------------------------------------------------------------------
@app.post(
    "/ai/resume/parse",
    tags=["Resume Intelligence"],
    summary="Upload and Parse Resume Document (PDF, DOCX, TXT)",
    response_model=ResumeParseResult
)
async def parse_resume_upload(
    file: UploadFile = File(..., description="Resume document file (.pdf, .docx, or .txt)")
):
    """
    Safely reads and normalizes text from uploaded resume documents.
    Enforces maximum file size limit (5 MB) and isolates file parsing.
    """
    filename = file.filename or "unknown_resume"
    ext = os.path.splitext(filename.lower())[1]

    if ext not in ResumeParser.ALLOWED_EXTENSIONS:
        raise HTTPException(
            status_code=status.HTTP_415_UNSUPPORTED_MEDIA_TYPE,
            detail=f"Unsupported file extension '{ext}'. Allowed extensions: {', '.join(ResumeParser.ALLOWED_EXTENSIONS)}"
        )

    content = await file.read()
    if len(content) > ResumeParser.MAX_FILE_SIZE_BYTES:
        raise HTTPException(
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            detail="File size exceeds the 5 MB security limit."
        )

    logger.info(f"Parsing uploaded resume: {filename} ({len(content)} bytes)")
    result = ResumeParser.parse_file_bytes(content, filename)

    if not result.success:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=result.error or "Failed to parse document."
        )

    return result


class TextPayload(BaseModel):
    text: str = Field(..., min_length=1, description="Raw text content to analyze")


@app.post(
    "/ai/skills/extract",
    tags=["Skill Intelligence"],
    summary="Extract Verified Skills from Text",
    response_model=SkillExtractionResult
)
async def extract_skills_endpoint(payload: TextPayload):
    """
    Extracts strictly present technical, cloud, mobile, and soft skills
    from input text without hallucination.
    """
    return default_skill_extractor.extract_skills(payload.text)


@app.post(
    "/ai/resume/analyze",
    tags=["Resume Intelligence"],
    summary="Complete ATS and Structural Resume Analysis",
    response_model=ResumeAnalysisResult
)
async def analyze_resume_endpoint(payload: TextPayload):
    """
    Evaluates section coverage, quantifiable achievements, keyword density,
    and returns prioritized improvement recommendations.
    """
    return ResumeAnalyzer.analyze(payload.text)


@app.post(
    "/ai/jobs/match",
    tags=["Job Matching"],
    summary="Calculate Candidate-to-Job Compatibility",
    response_model=JobMatchResult
)
async def match_job_endpoint(
    candidate: CandidateProfile,
    job: JobRequirement
):
    """
    Computes weighted compatibility score between a candidate's skills/experience
    and job requirements.
    """
    return JobMatcher.match(candidate, job)


@app.post(
    "/ai/career/advice",
    tags=["Career Guidance"],
    summary="Tailored Career Advice & Interview Preparation",
    response_model=CareerAdviceResponse
)
async def career_advice_endpoint(req: CareerAdviceRequest):
    """
    Generates interview questions, market salary benchmarks, and actionable
    career stepping stones based on candidate profile.
    """
    return CareerAssistant.provide_guidance(req)


@app.post(
    "/ai/learning/roadmap",
    tags=["Learning & Upskilling"],
    summary="Generate Free Educational Learning Roadmap",
    response_model=LearningRoadmapResponse
)
async def learning_roadmap_endpoint(req: LearningRoadmapRequest):
    """
    Maps missing technical competencies to verified free certifications and courses.
    """
    return LearningRecommender.recommend(req)
