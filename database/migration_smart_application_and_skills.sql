-- =====================================================================
-- JobGuard AI - Migration: Smart Job Application & Free Course System
-- Adds tables for Customized Resumes, Cover Letters, Learning Guides,
-- Skill Assessments, Free Courses, and Alert Deduplication.
-- =====================================================================

USE jobguard_ai;

-- 1. Customized Resumes Table
CREATE TABLE IF NOT EXISTS customized_resumes (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    job_id VARCHAR(64) NOT NULL,
    original_resume_id VARCHAR(64) NOT NULL,
    target_job_title VARCHAR(200) NOT NULL,
    target_company VARCHAR(150) NOT NULL,
    customized_summary TEXT NOT NULL,
    highlighted_skills TEXT NOT NULL,
    reordered_experience TEXT NOT NULL,
    tailored_projects TEXT NOT NULL,
    suggested_improvements TEXT NOT NULL,
    status ENUM('draft', 'approved', 'rejected') NOT NULL DEFAULT 'draft',
    user_notes TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_cust_res_user (user_id),
    INDEX idx_cust_res_job (job_id),
    CONSTRAINT fk_cust_res_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_cust_res_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Cover Letters Table
CREATE TABLE IF NOT EXISTS cover_letters (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    job_id VARCHAR(64) NOT NULL,
    customized_resume_id VARCHAR(64) NULL,
    recipient_name VARCHAR(150) NULL,
    company_name VARCHAR(150) NOT NULL,
    job_title VARCHAR(200) NOT NULL,
    letter_content TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_cover_user (user_id),
    INDEX idx_cover_job (job_id),
    CONSTRAINT fk_cover_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_cover_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Enhance job_applications with application methods & references
ALTER TABLE job_applications
    ADD COLUMN IF NOT EXISTS application_method ENUM('integrated', 'external') NOT NULL DEFAULT 'integrated',
    ADD COLUMN IF NOT EXISTS external_reference_id VARCHAR(100) NULL,
    ADD COLUMN IF NOT EXISTS provider_response TEXT NULL,
    ADD COLUMN IF NOT EXISTS customized_resume_id VARCHAR(64) NULL,
    ADD COLUMN IF NOT EXISTS cover_letter_id VARCHAR(64) NULL,
    ADD COLUMN IF NOT EXISTS user_confirmed_at TIMESTAMP NULL;

-- 4. Enhance courses table with free platform details & pricing transparency
ALTER TABLE courses
    ADD COLUMN IF NOT EXISTS platform_name VARCHAR(100) NOT NULL DEFAULT 'Official Documentation',
    ADD COLUMN IF NOT EXISTS content_pricing_type ENUM('completely_free', 'free_with_paid_certificate', 'free_audit', 'paid') NOT NULL DEFAULT 'completely_free',
    ADD COLUMN IF NOT EXISTS certificate_included TINYINT(1) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS skills_covered TEXT NULL,
    ADD COLUMN IF NOT EXISTS prerequisites TEXT NULL;

-- 5. Complete Skill Learning Guides Table
CREATE TABLE IF NOT EXISTS skill_learning_guides (
    id VARCHAR(64) PRIMARY KEY,
    skill_name VARCHAR(100) NOT NULL UNIQUE,
    meaning TEXT NOT NULL,
    why_it_matters TEXT NOT NULL,
    prerequisites TEXT NOT NULL,
    ordered_topics TEXT NOT NULL,
    recommended_resources TEXT NOT NULL,
    practical_exercises TEXT NOT NULL,
    mini_projects TEXT NOT NULL,
    portfolio_project TEXT NOT NULL,
    employer_demonstration_guide TEXT NOT NULL,
    resume_addition_tips TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_guide_skill (skill_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Skill Assessments Table
CREATE TABLE IF NOT EXISTS skill_assessments (
    id VARCHAR(64) PRIMARY KEY,
    skill_name VARCHAR(100) NOT NULL,
    title VARCHAR(200) NOT NULL,
    difficulty_level VARCHAR(50) NOT NULL DEFAULT 'Intermediate',
    questions TEXT NOT NULL,
    practical_task TEXT NOT NULL,
    passing_score INT NOT NULL DEFAULT 70,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assess_skill (skill_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. User Assessment Attempts Table
CREATE TABLE IF NOT EXISTS user_assessment_attempts (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    assessment_id VARCHAR(64) NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    score_percent INT NOT NULL,
    passed TINYINT(1) NOT NULL DEFAULT 0,
    project_submission_link VARCHAR(500) NULL,
    project_description TEXT NULL,
    feedback TEXT NOT NULL,
    skill_verified TINYINT(1) NOT NULL DEFAULT 0,
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_uat_user (user_id),
    INDEX idx_uat_assess (assessment_id),
    CONSTRAINT fk_uat_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Job Alert Notification Deduplication Log
CREATE TABLE IF NOT EXISTS job_alert_logs (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    job_id VARCHAR(64) NOT NULL,
    channel ENUM('in_app', 'email', 'whatsapp') NOT NULL,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_user_job_channel (user_id, job_id, channel),
    INDEX idx_jal_user (user_id),
    CONSTRAINT fk_jal_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_jal_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Insert verified FREE courses from legitimate platforms
INSERT INTO courses (id, title, provider, platform_name, duration, level, skill_category, content_pricing_type, certificate_included, description, url, modules, skills_covered, is_active)
VALUES
('fcc_kotlin_01', 'Kotlin Course for Beginners (Android App Development)', 'freeCodeCamp.org', 'freeCodeCamp', '6 Hours', 'Beginner', 'Kotlin', 'completely_free', 1, 'Full video course by freeCodeCamp covering Kotlin variables, control flow, functions, OOP, null safety, and building native Android apps.', 'https://www.freecodecamp.org/news/kotlin-course-for-beginners/', '["Kotlin Fundamentals & Syntax","Null Safety & Smart Casts","Object Oriented Programming in Kotlin","Kotlin Collections & Lambdas","Building Your First Android App"]', '["Kotlin","Android SDK","OOP","Functions"]', 1),

('fcc_compose_02', 'Android Development with Jetpack Compose', 'freeCodeCamp.org', 'freeCodeCamp', '8 Hours', 'Intermediate', 'Jetpack Compose', 'completely_free', 1, 'Learn modern Android development using Jetpack Compose declarative UI toolkit. Build production-grade UI, handle state hoisting, and animations.', 'https://www.youtube.com/watch?v=12b3WGc4y2s', '["Declarative UI Thinking","State Hoisting & ViewModel State","LazyColumn & LazyRow Optimization","Theme, Typography & Material 3","Navigation Compose & Deep Links"]', '["Jetpack Compose","Kotlin","Material 3","UI/UX"]', 1),

('ms_learn_cicd_03', 'Automate Android Builds with GitHub Actions', 'Microsoft Learn', 'Microsoft Learn', '4 Hours', 'Intermediate', 'CI/CD', 'completely_free', 0, 'Microsoft Learn self-paced module on designing automated CI/CD pipelines with GitHub Actions to test, build, and package Android APKs/AABs.', 'https://learn.microsoft.com/en-us/training/modules/github-actions-ci/', '["Introduction to Continuous Integration","Workflow Syntax & Triggers","Running Gradle unit tests on Pull Requests","Publishing Release Artifacts securely"]', '["CI/CD","Git","GitHub Actions","Automation"]', 1),

('google_android_hilt_04', 'Dependency Injection in Android with Hilt (Official Codelab)', 'Google Developers', 'Google Skillshop', '3 Hours', 'Intermediate', 'Hilt DI', 'completely_free', 0, 'Official Google developer guide and interactive codelab on structuring decoupled Android apps with Dagger Hilt.', 'https://developer.android.com/codelabs/android-hilt', '["Why Dependency Injection?","Adding Hilt to Android Gradle","Field & Constructor Injection","Providing Custom Interface Bindings","Hilt with Android ViewModels"]', '["Hilt DI","Dagger","Clean Architecture","Unit Testing"]', 1),

('odin_git_github_05', 'Git & Version Control in Practice', 'The Odin Project', 'The Odin Project', '5 Hours', 'Beginner', 'Git', 'completely_free', 0, 'Complete open-source curriculum by The Odin Project covering Git branching, merge conflict resolution, rebasing, and collaborating on GitHub.', 'https://www.theodinproject.com/lessons/foundations-git-basics', '["Git Basics: Init, Add, Commit, Push","Branching & Pull Request Workflows","Merge Conflicts Resolution","Semantic Commit Messages & Rebasing"]', '["Git","Version Control","Collaboration","GitHub"]', 1),

('kaggle_python_sql_06', 'Intro to SQL & Relational Databases', 'Kaggle Learn', 'Kaggle Learn', '4 Hours', 'Beginner', 'SQL', 'completely_free', 1, 'Hands-on interactive browser-based SQL course on Kaggle with free shareable certificate upon completion.', 'https://www.kaggle.com/learn/intro-to-sql', '["SELECT, FROM & WHERE filtering","GROUP BY, HAVING & Aggregations","JOINs: INNER, LEFT, RIGHT","Subqueries & CTEs"]', '["SQL","Database Design","Data Persistence"]', 1),

('coursera_audit_testing_07', 'Software Testing & Automation in Kotlin', 'Meta / Coursera', 'Coursera', '12 Hours', 'Intermediate', 'Unit Testing', 'free_audit', 0, 'High-rated software engineering course on Coursera available with 100% free audit access for all lecture videos, readings, and practice problems.', 'https://www.coursera.org/learn/software-testing', '["Unit Testing Principles with JUnit","Mocking Dependencies with Mockk","Integration & Regression Testing","Code Coverage & Test-Driven Development (TDD)"]', '["Unit Testing","JUnit","Mockk","TDD"]', 1)
ON DUPLICATE KEY UPDATE title=VALUES(title), platform_name=VALUES(platform_name), content_pricing_type=VALUES(content_pricing_type), url=VALUES(url), skills_covered=VALUES(skills_covered);

-- 10. Seed AI-Generated Complete Learning Guides
INSERT INTO skill_learning_guides (id, skill_name, meaning, why_it_matters, prerequisites, ordered_topics, recommended_resources, practical_exercises, mini_projects, portfolio_project, employer_demonstration_guide, resume_addition_tips)
VALUES
(
    'guide_hilt',
    'Hilt DI',
    'Hilt is Android official dependency injection library built on top of Dagger to simplify DI architecture and testing in Android apps.',
    'Modern Android enterprise vacancies at companies like Google, Spotify, and Microsoft require modular codebases where classes receive their dependencies rather than constructing them internally.',
    '["Kotlin Fundamentals","Object-Oriented Programming (Interfaces, Inheritance)","Android Architecture Components (ViewModel, Repository)"]',
    '["1. Understanding Inversion of Control (IoC) and Dependency Injection","2. Adding Hilt Gradle plugins & @HiltAndroidApp","3. Constructor Injection with @Inject","4. Creating Modules with @Module and @InstallIn","5. Providing Interface Implementations with @Binds & @Provides","6. Injecting ViewModels with @HiltViewModel","7. Custom Qualifiers (@Named and custom annotations)","8. Testing with @HiltAndroidTest and fake test modules"]',
    '[{"title":"Official Google Android Hilt Codelab","platform":"Google Developers","type":"completely_free","url":"https://developer.android.com/codelabs/android-hilt"},{"title":"Dagger Hilt Masterclass Video","platform":"freeCodeCamp","type":"completely_free","url":"https://www.freecodecamp.org"}]',
    '["Exercise 1: Convert a manual repository factory to @Inject constructor injection.","Exercise 2: Create a NetworkModule providing Retrofit & OkHttpClient singletons.","Exercise 3: Write a unit test replacing production API with a mock module."]',
    '["Mini-Project 1: User Profile viewer injecting Room DAO and API service.","Mini-Project 2: Weather tracker app with distinct dev and prod API configurations."]',
    'Multi-Module Offline-First E-Commerce App featuring feature modules, core network module, and local room persistence cleanly orchestrated via Hilt DI.',
    'Publish the GitHub repository with an architecture diagram illustrating the dependency graph. Mention @HiltViewModel and custom scope usage during technical interviews.',
    'Add bullet point: Engineered modular Android architecture utilizing Dagger Hilt for dependency injection, reducing boilerplate by 45% and elevating unit test coverage.'
),
(
    'guide_stateflow',
    'StateFlow',
    'StateFlow is a state-holder observable flow that emits the current and new state updates to its collectors in a lifecycle-aware manner.',
    'StateFlow is the gold standard for reactive state modeling in Jetpack Compose, ensuring seamless UI synchronization without race conditions or memory leaks.',
    '["Kotlin Coroutines basics","Kotlin Flow concepts","ViewModel lifecycle"]',
    '["1. Difference between cold Flow and hot StateFlow","2. MutableStateFlow vs read-only StateFlow encapsulation","3. State hoisting in Jetpack Compose","4. collectAsStateWithLifecycle() for lifecycle safety","5. Combining multiple StateFlows with combine and zip","6. Handling one-time UI events with Channel and SharedFlow"]',
    '[{"title":"StateFlow and SharedFlow Official Guide","platform":"Kotlin Docs","type":"completely_free","url":"https://developer.android.com/kotlin/flow/stateflow-and-sharedflow"},{"title":"Jetpack Compose State Deep Dive","platform":"Android Developers","type":"completely_free","url":"https://developer.android.com/jetpack/compose/state"}]',
    '["Exercise 1: Model UI state as a sealed interface (Loading, Success, Error).","Exercise 2: Implement search input debounce emitting filtered list via StateFlow.","Exercise 3: Collect state in Compose using collectAsStateWithLifecycle()."]',
    '["Mini-Project 1: Crypto currency ticker refreshing data in background and emitting live UI states.","Mini-Project 2: Multi-step checkout form preserving state across configuration changes."]',
    'Real-time Chat & Notification Client consuming WebSocket messages, transforming events via Flow operators, and rendering reactive Compose layouts with zero UI lag.',
    'Highlight how you avoid collecting flows when the app is in the background, saving device battery and preventing crashes.',
    'Add bullet point: Implemented unidirectional data flow (UDF) using Kotlin StateFlow and Jetpack Compose, eliminating UI inconsistency bugs across screen rotations.'
),
(
    'guide_unit_testing',
    'Unit Testing',
    'Automated unit testing verifies that individual functions, ViewModels, and repository logic execute correctly under simulated real-world conditions.',
    'Hiring managers look for developers who write testable code so production releases do not break when new features are added.',
    '["Kotlin functions & OOP","Basic JUnit syntax","Mocking concepts"]',
    '["1. JUnit 4 and JUnit 5 test lifecycle annotations (@Before, @Test, @After)","2. Mocking repositories and API responses using Mockk","3. Coroutines Test Dispatchers (StandardTestDispatcher & runTest)","4. Turbine library for testing Kotlin Flows and StateFlow emissions","5. Testing edge cases, exceptions, and network timeouts","6. Robolectric for local Android framework testing"]',
    '[{"title":"Android Testing Codelabs","platform":"Google Developers","type":"completely_free","url":"https://developer.android.com/training/testing"},{"title":"Software Testing Principles","platform":"Coursera (Free Audit)","type":"free_audit","url":"https://www.coursera.org/learn/software-testing"}]',
    '["Exercise 1: Write 5 unit tests for an email and password validator.","Exercise 2: Mock an API call failure and assert ViewModel emits Error state.","Exercise 3: Test a Flow emission sequence using Turbine."]',
    '["Mini-Project 1: Currency conversion engine with 100% test branch coverage.","Mini-Project 2: Shopping cart pricing calculator with discount rules tested via parameterized tests."]',
    'Production Task Management App with 80%+ unit and integration test coverage integrated into a continuous GitHub Actions pipeline.',
    'Demonstrate code coverage reports in pull requests and explain how you structure classes with interfaces to enable effortless mocking.',
    'Add bullet point: Authored 120+ unit tests using JUnit5, Mockk, and Turbine, maintaining 85% test coverage and catching 14 regressions before production deployment.'
)
ON DUPLICATE KEY UPDATE meaning=VALUES(meaning), why_it_matters=VALUES(why_it_matters), ordered_topics=VALUES(ordered_topics), practical_exercises=VALUES(practical_exercises), portfolio_project=VALUES(portfolio_project);

-- 11. Seed Skill Assessments & Quizzes
INSERT INTO skill_assessments (id, skill_name, title, difficulty_level, questions, practical_task, passing_score)
VALUES
(
    'assess_hilt_01',
    'Hilt DI',
    'Hilt Dependency Injection Competency Quiz & Task',
    'Intermediate',
    '[{"id":"q1","question":"Which annotation is required on the Android Application class to trigger Hilt code generation?","options":["@HiltAndroidApp","@EnableHilt","@InjectApplication","@HiltModule"],"correct":0,"explanation":"@HiltAndroidApp triggers Hilt code generation, including a base class for your application that serves as the application-level dependency container."},{"id":"q2","question":"How do you inject a ViewModel in a modern Android activity or composable with Hilt?","options":["hiltViewModel() or @HiltViewModel","new ViewModel()","@Inject ViewModel","ViewModelProvider.get()"],"correct":0,"explanation":"Annotating the ViewModel with @HiltViewModel and using hiltViewModel() in Compose injects dependencies automatically."},{"id":"q3","question":"Which annotation is used when providing an interface implementation where the class constructor cannot be annotated?","options":["@Binds or @Provides inside a @Module","@InjectInterface","@SingletonOnly","@Autowired"],"correct":0,"explanation":"@Provides inside a @Module annotated class is used to provide instances of classes from third-party libraries or interfaces."}]',
    'Configure a dependency injection module that provides a Singleton OkHttpClient with a 30-second timeout and inject it into a NetworkRepository.',
    70
),
(
    'assess_stateflow_02',
    'StateFlow',
    'Kotlin StateFlow & Reactive State Assessment',
    'Intermediate',
    '[{"id":"q1","question":"What is the primary difference between a standard Kotlin Flow and a StateFlow?","options":["StateFlow is a hot flow that always retains and emits its current value to collectors","StateFlow is only for Room databases","Flow cannot emit lists","StateFlow cannot be collected in Coroutines"],"correct":0,"explanation":"StateFlow is a hot observable stream that holds a single current value and emits updates to any active collector."},{"id":"q2","question":"Why is collectAsStateWithLifecycle preferred over collectAsState in Jetpack Compose on Android?","options":["It pauses flow collection when the app is in the background, saving resources","It is 10 times faster","It works without coroutines","It disables recomposition"],"correct":0,"explanation":"collectAsStateWithLifecycle collects values in a lifecycle-aware manner, stopping flow collection when the Lifecycle drops below the specified state."},{"id":"q3","question":"How should UI State typically be exposed from an Android ViewModel?","options":["As an immutable StateFlow (read-only) backed by a private MutableStateFlow","As a public public var","As a LiveData<Any>","As a global static variable"],"correct":0,"explanation":"Encapsulation best practices require a private MutableStateFlow with a public read-only StateFlow exposed using asStateFlow()."}]',
    'Create a ViewModel that models search results state with Loading, Success, and Empty states using MutableStateFlow and debounces query changes by 300ms.',
    70
),
(
    'assess_testing_03',
    'Unit Testing',
    'Android Unit Testing & Verification Assessment',
    'Intermediate',
    '[{"id":"q1","question":"Which Kotlin coroutines test function runs tests in a single thread and skips delays virtualized in test dispatchers?","options":["runTest","runBlocking","GlobalScope.launch","asyncTest"],"correct":0,"explanation":"runTest automatically skips delay() calls in tests and uses a TestCoroutineScheduler."},{"id":"q2","question":"In Mockk, what construct is used to define the mock return value of a suspend function?","options":["coEvery { ... } returns ...","every { ... } returns ...","mockSuspend { ... }","when { ... }"],"correct":0,"explanation":"coEvery is specifically used in Mockk to stub coroutine suspend functions."},{"id":"q3","question":"What does test code coverage measure?","options":["The percentage of lines or branches executed during test suite runs","The speed of tests","The size of the APK","The number of comments in tests"],"correct":0,"explanation":"Code coverage measures the percentage of code statements, branches, and functions that are executed when automated tests run."}]',
    'Write a unit test with Mockk that verifies your Repository handles HTTP 404 error and maps it to a domain-level Resource.Error result.',
    70
)
ON DUPLICATE KEY UPDATE questions=VALUES(questions), practical_task=VALUES(practical_task), passing_score=VALUES(passing_score);

