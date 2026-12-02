"""
JobGuard AI - Skill Extractor Module
Extracts technical, cloud, database, architecture, and professional skills
using regex boundary matching and an extensible skill taxonomy.
Does NOT hallucinate or invent skills not found in the source text.
Prepared for future spaCy / token entity recognition.
"""

import re
from typing import Dict, List, Set, Optional
from pydantic import BaseModel, Field


class SkillExtractionResult(BaseModel):
    total_skills_found: int
    extracted_skills: List[str]
    categorized_skills: Dict[str, List[str]]
    extraction_method: str = "rule_based_boundary_v1"
    spacy_enhanced: bool = False
    raw_matches_count: int = 0


class SkillExtractor:
    """
    Extracts skills strictly found in resume text.
    Uses precise regex word boundaries to prevent false positives.
    """

    # Comprehensive, extensible taxonomy of verified industry skills
    DEFAULT_SKILL_TAXONOMY: Dict[str, List[str]] = {
        "Languages": [
            "Python", "Kotlin", "Java", "C++", "C#", "C", "Go", "Golang", "Rust",
            "TypeScript", "JavaScript", "PHP", "Swift", "Ruby", "Scala", "Dart",
            "SQL", "R", "Bash", "Shell"
        ],
        "Mobile Development": [
            "Android SDK", "Jetpack Compose", "Flutter", "React Native", "iOS",
            "SwiftUI", "Coroutines", "Flow", "Room DB", "Hilt", "Dagger", "Retrofit",
            "Material 3", "MVVM", "Clean Architecture", "WorkManager"
        ],
        "Frameworks & Libraries": [
            "FastAPI", "Django", "Flask", "Spring Boot", "Node.js", "Express",
            "React", "Next.js", "Vue.js", "Angular", "Laravel", "PyTorch",
            "TensorFlow", "scikit-learn", "Pandas", "NumPy"
        ],
        "Databases & Storage": [
            "MySQL", "PostgreSQL", "SQLite", "MongoDB", "Redis", "Cassandra",
            "Room", "MariaDB", "Oracle", "DynamoDB", "Elasticsearch"
        ],
        "Cloud, DevOps & Tools": [
            "Docker", "Kubernetes", "AWS", "Google Cloud", "GCP", "Azure",
            "Git", "GitHub", "GitLab", "CI/CD", "Linux", "Apache", "Nginx",
            "Terraform", "Postman", "ADB"
        ],
        "AI, ML & Data": [
            "Machine Learning", "Deep Learning", "Natural Language Processing",
            "NLP", "Large Language Models", "LLM", "Transformers", "BERT",
            "Hugging Face", "Computer Vision", "Data Scraping", "Data Cleaning"
        ],
        "Professional & Soft Skills": [
            "Agile", "Scrum", "Problem Solving", "Team Leadership",
            "Code Review", "Unit Testing", "System Design", "REST API Design",
            "Critical Thinking", "Technical Documentation"
        ]
    }

    def __init__(self, custom_taxonomy: Optional[Dict[str, List[str]]] = None):
        self.taxonomy = custom_taxonomy or self.DEFAULT_SKILL_TAXONOMY
        self._compiled_patterns: Dict[str, tuple[str, re.Pattern]] = {}
        self._compile_patterns()

    def _compile_patterns(self):
        """Pre-compile regex patterns with strict word boundaries to avoid false positives."""
        for category, skills in self.taxonomy.items():
            for skill in skills:
                # Handle special characters in names like C++, C#, .NET
                escaped = re.escape(skill)
                # If skill ends with + or #, boundary \b won't match after non-word chars
                if skill.endswith("++") or skill.endswith("#"):
                    pattern = rf"(?i)(?:\b|^){escaped}(?:\b|$|\s|[,.;\n])"
                elif skill.startswith("."):
                    pattern = rf"(?i)(?:\s|^){escaped}\b"
                else:
                    pattern = rf"(?i)\b{escaped}\b"

                self._compiled_patterns[skill] = (category, re.compile(pattern))

    def extract_skills(self, text: str) -> SkillExtractionResult:
        """
        Scan text against the taxonomy.
        Returns ONLY skills that explicitly appear in the text.
        """
        if not text or not text.strip():
            return SkillExtractionResult(
                total_skills_found=0,
                extracted_skills=[],
                categorized_skills={cat: [] for cat in self.taxonomy},
                raw_matches_count=0
            )

        found_skills: Set[str] = set()
        categorized: Dict[str, List[str]] = {cat: [] for cat in self.taxonomy}
        raw_count = 0

        for skill, (category, regex) in self._compiled_patterns.items():
            matches = regex.findall(text)
            if matches:
                found_skills.add(skill)
                categorized[category].append(skill)
                raw_count += len(matches)

        # Sort results alphabetically within each category
        for cat in categorized:
            categorized[cat].sort()

        sorted_skills = sorted(list(found_skills))

        return SkillExtractionResult(
            total_skills_found=len(sorted_skills),
            extracted_skills=sorted_skills,
            categorized_skills=categorized,
            extraction_method="rule_based_boundary_v1",
            spacy_enhanced=False,
            raw_matches_count=raw_count
        )


# Global default instance
default_skill_extractor = SkillExtractor()
