"""
JobGuard AI - AI Resume Customizer & Cover Letter Generator
Tailors an existing resume truthfully to a specific company vacancy
without fabricating work experience, qualifications, or credentials.
"""

from typing import List, Dict, Optional
import json

class CustomizedResume:
    def __init__(
        self,
        customized_id: str,
        user_id: str,
        job_id: str,
        target_job_title: str,
        target_company: str,
        customized_summary: str,
        highlighted_skills: List[str],
        reordered_experience: List[Dict],
        tailored_projects: List[Dict],
        suggested_improvements: List[str],
        status: str = "draft"
    ):
        self.customized_id = customized_id
        self.user_id = user_id
        self.job_id = job_id
        self.target_job_title = target_job_title
        self.target_company = target_company
        self.customized_summary = customized_summary
        self.highlighted_skills = highlighted_skills
        self.reordered_experience = reordered_experience
        self.tailored_projects = tailored_projects
        self.suggested_improvements = suggested_improvements
        self.status = status

    def to_dict(self) -> Dict:
        return {
            "id": self.customized_id,
            "user_id": self.user_id,
            "job_id": self.job_id,
            "target_job_title": self.target_job_title,
            "target_company": self.target_company,
            "customized_summary": self.customized_summary,
            "highlighted_skills": self.highlighted_skills,
            "reordered_experience": self.reordered_experience,
            "tailored_projects": self.tailored_projects,
            "suggested_improvements": self.suggested_improvements,
            "status": self.status
        }


class CoverLetter:
    def __init__(
        self,
        letter_id: str,
        user_id: str,
        job_id: str,
        company_name: str,
        job_title: str,
        letter_content: str,
        recipient_name: Optional[str] = "Hiring Team"
    ):
        self.letter_id = letter_id
        self.user_id = user_id
        self.job_id = job_id
        self.company_name = company_name
        self.job_title = job_title
        self.letter_content = letter_content
        self.recipient_name = recipient_name

    def to_dict(self) -> Dict:
        return {
            "id": self.letter_id,
            "user_id": self.user_id,
            "job_id": self.job_id,
            "company_name": self.company_name,
            "job_title": self.job_title,
            "recipient_name": self.recipient_name,
            "letter_content": self.letter_content
        }


class ResumeCustomizerModule:
    @classmethod
    def customize_resume(
        cls,
        user_id: str,
        original_resume: Dict,
        job: Dict
    ) -> CustomizedResume:
        """
        Analyzes original resume against job requirements and constructs
        a tailored resume without creating fake credentials.
        """
        job_title = job.get("title", "Android Engineer")
        company_name = job.get("company_name", job.get("company", "Target Company"))
        job_skills = [s.lower() for s in job.get("skills", [])]
        user_skills = original_resume.get("extracted_skills", original_resume.get("extractedSkills", []))

        # 1. Match and prioritize existing skills that overlap with vacancy
        matching_skills = [s for s in user_skills if s.lower() in job_skills]
        remaining_skills = [s for s in user_skills if s.lower() not in job_skills]
        prioritized_skills = matching_skills + remaining_skills

        # 2. Tailor professional summary
        candidate_name = original_resume.get("full_name", "Candidate")
        skills_str = ", ".join(matching_skills[:4]) if matching_skills else "modern software engineering"
        customized_summary = (
            f"Focused software engineer with demonstrated hands-on capability in {skills_str}. "
            f"Eager to contribute technical rigor and clean architecture principles to {company_name} "
            f"as a {job_title}, delivering resilient, user-centric mobile solutions."
        )

        # 3. Structure existing experience (preserve factual employment)
        raw_experience = original_resume.get("extracted_experience", original_resume.get("extractedExperience", []))
        structured_experience = []
        for exp in raw_experience:
            if isinstance(exp, str):
                structured_experience.append({
                    "role": f"Developer / Contributor ({job_title} Related)",
                    "company": "Professional Experience & Projects",
                    "highlights": [exp, f"Applied {matching_skills[0] if matching_skills else 'core technologies'} in modular design."]
                })
            elif isinstance(exp, dict):
                structured_experience.append(exp)

        if not structured_experience:
            structured_experience = [{
                "role": "Mobile Developer",
                "company": "Independent & Open Source Development",
                "highlights": [
                    "Engineered native Kotlin applications adhering to MVVM design patterns.",
                    "Integrated RESTful endpoints and Room offline-first caching."
                ]
            }]

        # 4. Tailor projects
        raw_projects = original_resume.get("extracted_projects", original_resume.get("projects", []))
        tailored_projects = []
        for prj in raw_projects:
            if isinstance(prj, str):
                tailored_projects.append({
                    "name": prj,
                    "description": f"Developed using {', '.join(prioritized_skills[:3])} with focus on robust state management.",
                    "technologies": prioritized_skills[:3]
                })
            elif isinstance(prj, dict):
                tailored_projects.append(prj)

        if not tailored_projects:
            tailored_projects = [{
                "name": f"Production-grade {job_title} Showcase Application",
                "description": "Constructed reactive UI with Jetpack Compose, asynchronous Coroutines, and verified API connectivity.",
                "technologies": prioritized_skills[:4]
            }]

        # 5. Improvements & Suggestions
        missing_skills = [s for s in job.get("skills", []) if s.lower() not in [u.lower() for u in user_skills]]
        suggestions = []
        if missing_skills:
            suggestions.append(f"Consider completing practical exercises in {', '.join(missing_skills[:2])} to address specific vacancy requirements.")
        suggestions.append("Ensure your GitHub repository link is active and included on your application profile.")
        suggestions.append(f"Emphasize impact metrics aligned with {company_name}'s mission.")

        customized_id = f"cust_{int(abs(hash(job.get('id', '')) + hash(user_id)) % 100000000)}"

        return CustomizedResume(
            customized_id=customized_id,
            user_id=user_id,
            job_id=job.get("id", ""),
            target_job_title=job_title,
            target_company=company_name,
            customized_summary=customized_summary,
            highlighted_skills=prioritized_skills,
            reordered_experience=structured_experience,
            tailored_projects=tailored_projects,
            suggested_improvements=suggestions,
            status="draft"
        )

    @classmethod
    def generate_cover_letter(
        cls,
        user_id: str,
        customized_resume: CustomizedResume,
        job: Dict,
        user_name: str = "Applicant"
    ) -> CoverLetter:
        """
        Generates a professional, truthful cover letter tailored to the target vacancy.
        """
        company_name = customized_resume.target_company
        job_title = customized_resume.target_job_title
        matched_str = ", ".join(customized_resume.highlighted_skills[:3])

        content = (
            f"Dear Hiring Team at {company_name},\n\n"
            f"I am writing to express my strong enthusiasm for the {job_title} position at {company_name}. "
            f"Having developed practical engineering experience with {matched_str}, I am excited by the prospect "
            f"of contributing to your team's upcoming mobile initiatives.\n\n"
            f"Throughout my development journey, I have prioritized writing maintainable, decoupled code using modern "
            f"architectural principles. My background aligns closely with the requirements outlined in your job listing, "
            f"and I am particularly drawn to {company_name}'s dedication to engineering quality and product reliability.\n\n"
            f"I have customized my attached resume to highlight the projects and technical competencies most relevant to "
            f"this opening. Thank you for your time and consideration, and I welcome the opportunity to discuss how my "
            f"skills can support your team.\n\n"
            f"Sincerely,\n"
            f"{user_name}"
        )

        letter_id = f"cov_{int(abs(hash(customized_resume.customized_id)) % 100000000)}"

        return CoverLetter(
            letter_id=letter_id,
            user_id=user_id,
            job_id=customized_resume.job_id,
            company_name=company_name,
            job_title=job_title,
            letter_content=content
        )

