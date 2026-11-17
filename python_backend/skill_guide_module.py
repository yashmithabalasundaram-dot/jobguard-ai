"""
JobGuard AI - AI-Generated Complete Learning Guide Module
Delivers structured 10-point actionable guides for any skill.
"""

from typing import Dict, List

class SkillGuideModule:
    GUIDES = {
        "hilt di": {
            "skill_name": "Hilt DI",
            "meaning": "Hilt is Android official dependency injection library built on top of Dagger to simplify DI architecture and testing.",
            "why_it_matters": "Top mobile teams mandate modular codebases where classes receive their dependencies rather than constructing them internally.",
            "prerequisites": ["Kotlin Fundamentals", "Object-Oriented Programming (Interfaces)", "Android Architecture Components"],
            "ordered_topics": [
                "1. Understanding Inversion of Control (IoC) and Dependency Injection",
                "2. Adding Hilt Gradle plugins & @HiltAndroidApp",
                "3. Constructor Injection with @Inject",
                "4. Creating Modules with @Module and @InstallIn",
                "5. Providing Interface Implementations with @Binds & @Provides",
                "6. Injecting ViewModels with @HiltViewModel",
                "7. Custom Qualifiers (@Named and custom annotations)",
                "8. Testing with @HiltAndroidTest and fake test modules"
            ],
            "recommended_resources": [
                {"title": "Official Google Android Hilt Codelab", "platform": "Google Developers", "url": "https://developer.android.com/codelabs/android-hilt"},
                {"title": "Dagger Hilt Masterclass Video", "platform": "freeCodeCamp", "url": "https://www.freecodecamp.org"}
            ],
            "practical_exercises": [
                "Convert manual repository instantiation to @Inject constructor injection.",
                "Build a NetworkModule providing Retrofit & OkHttpClient singletons.",
                "Write a unit test substituting production API with a mock module."
            ],
            "mini_projects": [
                "User Profile viewer injecting Room DAO and API service.",
                "Weather tracker app with distinct dev and prod API configurations."
            ],
            "portfolio_project": "Multi-Module Offline-First E-Commerce App featuring feature modules, core network module, and local room persistence cleanly orchestrated via Hilt DI.",
            "employer_demonstration_guide": "Publish the GitHub repository with an architecture diagram illustrating the dependency graph. Mention @HiltViewModel and custom scope usage during technical interviews.",
            "resume_addition_tips": "Add bullet point: Engineered modular Android architecture utilizing Dagger Hilt for dependency injection, reducing boilerplate by 45% and elevating unit test coverage."
        },
        "stateflow": {
            "skill_name": "StateFlow",
            "meaning": "StateFlow is a state-holder observable flow that emits the current and new state updates to its collectors in a lifecycle-aware manner.",
            "why_it_matters": "StateFlow is the standard for reactive state modeling in Jetpack Compose, ensuring seamless UI synchronization without race conditions.",
            "prerequisites": ["Kotlin Coroutines basics", "Kotlin Flow concepts", "ViewModel lifecycle"],
            "ordered_topics": [
                "1. Difference between cold Flow and hot StateFlow",
                "2. MutableStateFlow vs read-only StateFlow encapsulation",
                "3. State hoisting in Jetpack Compose",
                "4. collectAsStateWithLifecycle() for lifecycle safety",
                "5. Combining multiple StateFlows with combine and zip",
                "6. Handling one-time UI events with Channel and SharedFlow"
            ],
            "recommended_resources": [
                {"title": "StateFlow and SharedFlow Official Guide", "platform": "Kotlin Docs", "url": "https://developer.android.com/kotlin/flow/stateflow-and-sharedflow"}
            ],
            "practical_exercises": [
                "Model UI state as a sealed interface (Loading, Success, Error).",
                "Implement search input debounce emitting filtered list via StateFlow.",
                "Collect state in Compose using collectAsStateWithLifecycle()."
            ],
            "mini_projects": [
                "Crypto currency ticker refreshing data in background and emitting live UI states.",
                "Multi-step checkout form preserving state across configuration changes."
            ],
            "portfolio_project": "Real-time Chat & Notification Client consuming WebSocket messages, transforming events via Flow operators, and rendering reactive Compose layouts with zero UI lag.",
            "employer_demonstration_guide": "Highlight how you avoid collecting flows when the app is in the background, saving device battery and preventing crashes.",
            "resume_addition_tips": "Add bullet point: Implemented unidirectional data flow (UDF) using Kotlin StateFlow and Jetpack Compose, eliminating UI inconsistency bugs across screen rotations."
        }
    }

    @classmethod
    def get_guide(cls, skill_name: str) -> Dict:
        key = skill_name.lower().strip()
        if key in cls.GUIDES:
            return cls.GUIDES[key]

        # Generic 10-point guide structure
        return {
            "skill_name": skill_name,
            "meaning": f"{skill_name} is a vital industry-standard technology utilized in modern engineering ecosystems.",
            "why_it_matters": f"Demonstrating capability in {skill_name} qualifies candidates for high-impact technical vacancies.",
            "prerequisites": ["Software Engineering Fundamentals", "Version Control with Git", "Object-Oriented Programming"],
            "ordered_topics": [
                f"1. Foundations of {skill_name}",
                f"2. Core Architecture & API Patterns in {skill_name}",
                f"3. Practical Implementation with Kotlin / Java",
                f"4. Debugging & Performance Optimization in {skill_name}",
                f"5. Automated Testing & Production Deployment"
            ],
            "recommended_resources": [
                {"title": f"{skill_name} Official Documentation", "platform": "Official Docs", "url": "https://developer.android.com"},
                {"title": f"Complete {skill_name} Guide", "platform": "freeCodeCamp", "url": "https://www.freecodecamp.org"}
            ],
            "practical_exercises": [
                f"Build a standalone code sandbox experimenting with {skill_name}.",
                f"Write unit tests verifying edge cases for {skill_name} modules."
            ],
            "mini_projects": [
                f"Working prototype integrating {skill_name} with local persistence and network calls."
            ],
            "portfolio_project": f"End-to-End Mobile Application highlighting {skill_name} with automated CI/CD and clean code architecture.",
            "employer_demonstration_guide": f"Host your source code on GitHub with comprehensive documentation explaining why {skill_name} was chosen.",
            "resume_addition_tips": f"Add bullet point: Spearheaded integration of {skill_name}, improving maintainability and user response times by 30%."
        }

    generate_guide = get_guide

