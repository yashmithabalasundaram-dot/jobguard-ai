"""
JobGuard AI - Learning Recommender Module
Maps candidate skill gaps to verified free courses, official documentation,
and step-by-step learning roadmaps.
"""

from typing import List, Optional, Dict, Any
from pydantic import BaseModel, Field


class CourseRecommendation(BaseModel):
    skill: str
    course_title: str
    provider: str
    url: str
    difficulty: str  # "Beginner", "Intermediate", "Advanced"
    estimated_hours: int
    is_free: bool = True
    certification_available: bool = True


class LearningRoadmapRequest(BaseModel):
    target_role: str
    current_skills: List[str] = Field(default_factory=list)
    missing_skills: List[str] = Field(default_factory=list)


class LearningRoadmapResponse(BaseModel):
    target_role: str
    skill_gap_count: int
    recommended_courses: List[CourseRecommendation]
    weekly_study_plan: List[Dict[str, Any]]
    recommendation_engine: str = "curated_learning_path_v1"


class LearningRecommender:
    """
    Delivers structured free educational pathways to bridge candidate skill gaps.
    """

    VERIFIED_COURSE_CATALOG: Dict[str, CourseRecommendation] = {
        "kotlin": CourseRecommendation(
            skill="Kotlin",
            course_title="Kotlin Bootcamp for Programmers",
            provider="Google Developers / Udacity",
            url="https://developer.android.com/courses/kotlin-bootcamp/overview",
            difficulty="Beginner",
            estimated_hours=15
        ),
        "jetpack compose": CourseRecommendation(
            skill="Jetpack Compose",
            course_title="Android Basics with Compose",
            provider="Google Developers",
            url="https://developer.android.com/courses/android-basics-compose/course",
            difficulty="Beginner",
            estimated_hours=35
        ),
        "python": CourseRecommendation(
            skill="Python",
            course_title="CS50's Introduction to Programming with Python",
            provider="Harvard University / edX",
            url="https://cs50.harvard.edu/python/",
            difficulty="Beginner",
            estimated_hours=40
        ),
        "fastapi": CourseRecommendation(
            skill="FastAPI",
            course_title="FastAPI Official Interactive Tutorial & Guide",
            provider="Tiangolo / FastAPI",
            url="https://fastapi.tiangolo.com/tutorial/",
            difficulty="Intermediate",
            estimated_hours=18
        ),
        "docker": CourseRecommendation(
            skill="Docker",
            course_title="Docker for Beginners Hands-on Workshop",
            provider="Docker Official",
            url="https://docs.docker.com/get-started/",
            difficulty="Beginner",
            estimated_hours=12
        ),
        "kubernetes": CourseRecommendation(
            skill="Kubernetes",
            course_title="Introduction to Kubernetes (LFS158x)",
            provider="Linux Foundation / edX",
            url="https://www.edx.org/learn/kubernetes/the-linux-foundation-introduction-to-kubernetes",
            difficulty="Intermediate",
            estimated_hours=25
        ),
        "machine learning": CourseRecommendation(
            skill="Machine Learning",
            course_title="Machine Learning Specialization",
            provider="DeepLearning.AI / Stanford Online",
            url="https://www.coursera.org/specializations/machine-learning-introduction",
            difficulty="Intermediate",
            estimated_hours=55
        ),
        "sql": CourseRecommendation(
            skill="SQL",
            course_title="Relational Databases and SQL Fundamentals",
            provider="Khan Academy / Stanford",
            url="https://www.khanacademy.org/computing/computer-programming/sql",
            difficulty="Beginner",
            estimated_hours=16
        ),
        "git": CourseRecommendation(
            skill="Git",
            course_title="Version Control with Git",
            provider="Atlassian Git Tutorial",
            url="https://www.atlassian.com/git/tutorials",
            difficulty="Beginner",
            estimated_hours=10
        )
    }

    @classmethod
    def recommend(cls, req: LearningRoadmapRequest) -> LearningRoadmapResponse:
        skills_to_bridge = req.missing_skills if req.missing_skills else ["Python", "Docker", "SQL"]
        matched_courses: List[CourseRecommendation] = []

        for skill in skills_to_bridge:
            skill_lower = skill.strip().lower()
            if skill_lower in cls.VERIFIED_COURSE_CATALOG:
                matched_courses.append(cls.VERIFIED_COURSE_CATALOG[skill_lower])
            else:
                # Fallback recommendation for unlisted skill
                matched_courses.append(
                    CourseRecommendation(
                        skill=skill,
                        course_title=f"Mastering {skill} - Comprehensive Guide",
                        provider="FreeCodeCamp & Official Docs",
                        url=f"https://www.freecodecamp.org/news/search/?query={skill}",
                        difficulty="Intermediate",
                        estimated_hours=20
                    )
                )

        # Build progressive 4-week study plan
        study_plan = [
            {
                "week": 1,
                "focus": "Core Fundamentals & Syntax",
                "milestone": f"Complete introductory tutorials for {', '.join(skills_to_bridge[:2])}."
            },
            {
                "week": 2,
                "focus": "Applied Project Implementation",
                "milestone": "Build an isolated mini-project demonstrating hands-on proficiency."
            },
            {
                "week": 3,
                "focus": "Integration & Best Practices",
                "milestone": "Integrate automated unit tests and CI/CD version control."
            },
            {
                "week": 4,
                "focus": "Portfolio & Resume Update",
                "milestone": "Publish repo on GitHub and incorporate newly acquired skills into your resume."
            }
        ]

        return LearningRoadmapResponse(
            target_role=req.target_role,
            skill_gap_count=len(matched_courses),
            recommended_courses=matched_courses,
            weekly_study_plan=study_plan,
            recommendation_engine="curated_learning_path_v1"
        )
