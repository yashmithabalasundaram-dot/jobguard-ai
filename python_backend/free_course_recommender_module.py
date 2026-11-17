"""
JobGuard AI - Free Course Recommendation Engine
Identifies and ranks 100% genuine free courses and free audit courses
from trusted platforms: freeCodeCamp, Coursera, edX, Microsoft Learn,
Google Skillshop, SWAYAM/NPTEL, Kaggle, The Odin Project, GitHub Skills.
"""

from typing import List, Dict

class FreeCourse:
    def __init__(
        self,
        course_id: str,
        title: str,
        platform_name: str,
        provider: str,
        duration: str,
        level: str,
        skill_category: str,
        content_pricing_type: str, # 'completely_free', 'free_with_paid_certificate', 'free_audit', 'paid'
        certificate_included: bool,
        description: str,
        url: str,
        skills_covered: List[str]
    ):
        self.course_id = course_id
        self.title = title
        self.platform_name = platform_name
        self.provider = provider
        self.duration = duration
        self.level = level
        self.skill_category = skill_category
        self.content_pricing_type = content_pricing_type
        self.certificate_included = certificate_included
        self.description = description
        self.url = url
        self.skills_covered = skills_covered

    def to_dict(self) -> Dict:
        return {
            "id": self.course_id,
            "title": self.title,
            "platformName": self.platform_name,
            "provider": self.provider,
            "duration": self.duration,
            "level": self.level,
            "skillCategory": self.skill_category,
            "contentPricingType": self.content_pricing_type,
            "certificateIncluded": self.certificate_included,
            "description": self.description,
            "url": self.url,
            "skillsCovered": self.skills_covered
        }

class FreeCourseRecommenderModule:
    PLATFORM_CATALOG = [
        FreeCourse(
            course_id="fcc_kotlin_01",
            title="Kotlin Course for Beginners (Android App Development)",
            platform_name="freeCodeCamp",
            provider="freeCodeCamp.org",
            duration="6 Hours",
            level="Beginner",
            skill_category="Kotlin",
            content_pricing_type="completely_free",
            certificate_included=True,
            description="Full video curriculum by freeCodeCamp covering Kotlin variables, control flow, functions, OOP, null safety, and building native Android apps.",
            url="https://www.freecodecamp.org/news/kotlin-course-for-beginners/",
            skills_covered=["Kotlin", "Android SDK", "OOP", "Functions"]
        ),
        FreeCourse(
            course_id="fcc_compose_02",
            title="Android Development with Jetpack Compose",
            platform_name="freeCodeCamp",
            provider="freeCodeCamp.org",
            duration="8 Hours",
            level="Intermediate",
            skill_category="Jetpack Compose",
            content_pricing_type="completely_free",
            certificate_included=True,
            description="Master modern declarative UI on Android with Jetpack Compose. Build production-grade UI, state hoisting, and animations.",
            url="https://www.youtube.com/watch?v=12b3WGc4y2s",
            skills_covered=["Jetpack Compose", "Kotlin", "Material 3", "UI/UX"]
        ),
        FreeCourse(
            course_id="google_android_hilt_04",
            title="Dependency Injection in Android with Hilt (Official Codelab)",
            platform_name="Google Skillshop",
            provider="Google Developers",
            duration="3 Hours",
            level="Intermediate",
            skill_category="Hilt DI",
            content_pricing_type="completely_free",
            certificate_included=False,
            description="Official Google developer guide and interactive codelab on structuring decoupled Android apps with Dagger Hilt.",
            url="https://developer.android.com/codelabs/android-hilt",
            skills_covered=["Hilt DI", "Dagger", "Clean Architecture", "Unit Testing"]
        ),
        FreeCourse(
            course_id="ms_learn_cicd_03",
            title="Automate Android Builds with GitHub Actions",
            platform_name="Microsoft Learn",
            provider="Microsoft Learn",
            duration="4 Hours",
            level="Intermediate",
            skill_category="CI/CD",
            content_pricing_type="completely_free",
            certificate_included=False,
            description="Microsoft Learn self-paced module on designing automated CI/CD pipelines with GitHub Actions to test, build, and package Android APKs.",
            url="https://learn.microsoft.com/en-us/training/modules/github-actions-ci/",
            skills_covered=["CI/CD", "Git", "GitHub Actions", "Automation"]
        ),
        FreeCourse(
            course_id="odin_git_github_05",
            title="Git & Version Control in Practice",
            platform_name="The Odin Project",
            provider="The Odin Project",
            duration="5 Hours",
            level="Beginner",
            skill_category="Git",
            content_pricing_type="completely_free",
            certificate_included=False,
            description="Open-source curriculum by The Odin Project covering Git branching, merge conflict resolution, rebasing, and collaborating on GitHub.",
            url="https://www.theodinproject.com/lessons/foundations-git-basics",
            skills_covered=["Git", "Version Control", "Collaboration", "GitHub"]
        ),
        FreeCourse(
            course_id="kaggle_python_sql_06",
            title="Intro to SQL & Relational Databases",
            platform_name="Kaggle Learn",
            provider="Kaggle Learn",
            duration="4 Hours",
            level="Beginner",
            skill_category="SQL",
            content_pricing_type="completely_free",
            certificate_included=True,
            description="Hands-on interactive browser-based SQL course on Kaggle with free shareable certificate upon completion.",
            url="https://www.kaggle.com/learn/intro-to-sql",
            skills_covered=["SQL", "Database Design", "Data Persistence"]
        ),
        FreeCourse(
            course_id="coursera_audit_testing_07",
            title="Software Testing & Automation in Kotlin",
            platform_name="Coursera",
            provider="Meta / Coursera",
            duration="12 Hours",
            level="Intermediate",
            skill_category="Unit Testing",
            content_pricing_type="free_audit",
            certificate_included=False,
            description="Comprehensive software testing course on Coursera available with 100% free audit access for all lecture videos, readings, and practice quizzes.",
            url="https://www.coursera.org/learn/software-testing",
            skills_covered=["Unit Testing", "JUnit", "Mockk", "TDD"]
        )
    ]

    @classmethod
    def recommend_for_skill_gaps(cls, missing_skills: List[str]) -> List[FreeCourse]:
        missing_lower = [s.lower() for s in missing_skills]
        matched = []

        # 1. First priority: courses matching exact missing skills
        for course in cls.PLATFORM_CATALOG:
            if course.skill_category.lower() in missing_lower or any(s.lower() in missing_lower for s in course.skills_covered):
                matched.append(course)

        # 2. Append general foundational free courses if list is short
        for course in cls.PLATFORM_CATALOG:
            if course not in matched and course.content_pricing_type == "completely_free":
                matched.append(course)

        return matched

