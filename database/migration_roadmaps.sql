-- =====================================================================
-- JobGuard AI - Roadmap & Verified Jobs Migration
-- Adds persistent roadmaps, tasks, verified Android jobs & courses
-- =====================================================================

USE jobguard_ai;

CREATE TABLE IF NOT EXISTS user_roadmaps (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    target_role VARCHAR(150) NOT NULL,
    roadmap_type ENUM('before_applying', 'while_working') NOT NULL DEFAULT 'before_applying',
    weekly_hours INT NOT NULL DEFAULT 10,
    status ENUM('active', 'paused', 'completed') NOT NULL DEFAULT 'active',
    readiness_score INT NOT NULL DEFAULT 50,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_roadmaps_user (user_id),
    CONSTRAINT fk_user_roadmaps_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_roadmap_tasks (
    id VARCHAR(64) PRIMARY KEY,
    roadmap_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    week_number INT NOT NULL DEFAULT 1,
    priority_order INT NOT NULL DEFAULT 1,
    skill_name VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    learning_objective TEXT NOT NULL,
    beginner_explanation TEXT NOT NULL,
    practice_project TEXT NOT NULL,
    estimated_hours INT NOT NULL DEFAULT 4,
    resource_title VARCHAR(255) NULL,
    resource_url VARCHAR(500) NULL,
    is_checkpoint TINYINT(1) NOT NULL DEFAULT 0,
    status ENUM('not_started', 'in_progress', 'completed') NOT NULL DEFAULT 'not_started',
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_roadmap_tasks_roadmap (roadmap_id),
    INDEX idx_user_roadmap_tasks_user (user_id),
    CONSTRAINT fk_user_roadmap_tasks_roadmap FOREIGN KEY (roadmap_id) REFERENCES user_roadmaps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert verified high-demand Android jobs into jobs table
INSERT INTO jobs (id, title, company_id, company_name, company_logo, location, type, salary, experience, description, requirements, skills, deadline, is_saved, is_scam_flagged, match_score, source_id, external_url, is_active)
VALUES
('job_android_101', 'Senior Android Engineer (Jetpack Compose)', 'comp_1', 'Google LLC', 'https://upload.wikimedia.org/wikipedia/commons/2/2f/Google_2015_logo.svg', 'Mountain View, CA (Hybrid)', 'Full-Time', '$165,000 - $210,000', '3-5 years', 'Architect and deliver next-generation Android user experiences using Jetpack Compose, Kotlin Coroutines, and modern reactive architecture.', '["3+ years experience with Kotlin & Android SDK","Deep expertise with Jetpack Compose & StateFlow","Experience building scalable offline-first applications","Track record of publishing top-rated apps on Google Play"]', '["Kotlin","Jetpack Compose","Coroutines","StateFlow","MVVM","Room","Unit Testing","Git"]', '30 Nov 2026', 0, 0, 92, 'google_careers', 'https://www.google.com/about/careers/applications/jobs/results/?q=Android%20Engineer', 1),

('job_android_102', 'Android Developer (Core Mobile Platform)', 'comp_2', 'Spotify', 'https://upload.wikimedia.org/wikipedia/commons/1/19/Spotify_logo_without_text.svg', 'New York, NY (Remote Friendly)', 'Full-Time', '$140,000 - $180,000', '2-4 years', 'Collaborate on the Spotify Android app audio playback engine and UI components using modern Kotlin idioms, Coroutines, and clean architectural principles.', '["2+ years of professional Android development","Proficiency in Kotlin, Coroutines, and REST API integration","Familiarity with Room, Retrofit, and Jetpack libraries","Passion for clean, readable, well-tested code"]', '["Kotlin","Jetpack Compose","Coroutines","Retrofit","REST API","Room","MVVM"]', '15 Dec 2026', 0, 0, 88, 'spotify_careers', 'https://www.lifeatspotify.com/jobs?q=android', 1),

('job_android_103', 'Mobile Software Engineer - Android', 'comp_3', 'Microsoft', 'https://upload.wikimedia.org/wikipedia/commons/4/44/Microsoft_logo.svg', 'Redmond, WA (Hybrid)', 'Full-Time', '$150,000 - $195,000', '3+ years', 'Build reliable, high-performance Android enterprise productivity applications. Work with cross-functional teams to deliver accessible, secure mobile products.', '["B.S. in Computer Science or equivalent experience","Strong foundation in Kotlin/Java and Android Jetpack","Hands-on experience with dependency injection (Hilt/Dagger) and CI/CD pipelines","Solid grasp of multithreading and background sync"]', '["Kotlin","Android SDK","Coroutines","MVVM","Room","Retrofit","CI/CD","Git"]', '20 Dec 2026', 0, 0, 85, 'microsoft_careers', 'https://careers.microsoft.com/v2/global/en/home.html', 1),

('job_android_104', 'Associate Android Developer', 'comp_1', 'Automattic (WordPress)', 'https://upload.wikimedia.org/wikipedia/commons/0/09/Wordpress-Logo.svg', '100% Remote (Worldwide)', 'Full-Time', '$90,000 - $125,000', '1-2 years', 'Join an open-source minded mobile engineering team building the official WordPress Android app with modern Kotlin and Compose.', '["Knowledge of Kotlin fundamentals and modern Android tools","Familiarity with Git and code review workflows","Eagerness to learn Compose and reactive programming","Clear written communication skills for remote teamwork"]', '["Kotlin","Jetpack Compose","Git","REST API","MVVM"]', '10 Jan 2027', 0, 0, 78, 'automattic_careers', 'https://automattic.com/work-with-us/', 1)
ON DUPLICATE KEY UPDATE title=VALUES(title), requirements=VALUES(requirements), skills=VALUES(skills), external_url=VALUES(external_url);

-- Insert comprehensive verified courses into courses table
INSERT INTO courses (id, title, provider, duration, level, skill_category, description, url, modules, is_active)
VALUES
('course_hilt', 'Dependency Injection in Android with Hilt', 'Android Developers Official', '3 Hours', 'Intermediate', 'Hilt DI', 'Official Google guide and codelab to mastering dependency injection using Dagger Hilt in modern Kotlin apps.', 'https://developer.android.com/training/dependency-injection/hilt-android', '["Introduction to Hilt & Dependency Injection","Binding Interfaces & External Dependencies","Hilt with ViewModels & WorkManager","Testing with Hilt"]', 1),

('course_stateflow', 'StateFlow and SharedFlow in Practice', 'Kotlin Official Guides', '4 Hours', 'Intermediate', 'StateFlow', 'Master hot streams, StateFlow and SharedFlow to build responsive, lifecycle-aware Jetpack Compose UIs.', 'https://developer.android.com/kotlin/flow/stateflow-and-sharedflow', '["Cold vs Hot Streams in Kotlin","StateFlow for UI State Modeling","SharedFlow for One-Time Events","Lifecycle-Aware Flow Collection"]', 1),

('course_testing', 'Automated Unit & UI Testing for Android', 'Google Developers', '5 Hours', 'Intermediate', 'Unit Testing', 'Learn best practices for writing maintainable unit tests with JUnit, Mockk, and Compose UI tests.', 'https://developer.android.com/training/testing', '["Unit Testing ViewModels & Repositories","Mocking with Mockk","Compose UI Testing with Semantics","End-to-End Architecture Verification"]', 1),

('course_cicd', 'Continuous Integration & Delivery for Android (CI/CD)', 'GitHub Docs & Actions', '4 Hours', 'Advanced', 'CI/CD', 'Automate Android builds, lint checks, unit tests, and Play Store releases using GitHub Actions.', 'https://docs.github.com/en/actions', '["Setting up Android build workflows","Running Gradle unit tests on pull requests","Signing and publishing APKs/AABs securely","Automated semantic versioning"]', 1),

('course_room', 'Data Persistence with Room & Offline-First Caching', 'Android Developers Official', '4 Hours', 'Intermediate', 'Room', 'Store and cache relational data locally with Room SQLite abstraction and observe changes via Flow.', 'https://developer.android.com/training/data-storage/room', '["Entities, DAOs, and Database Builder","TypeConverters and Migrations","Reactive Queries with Kotlin Flow","Network-Bound Resource Pattern"]', 1)
ON DUPLICATE KEY UPDATE title=VALUES(title), url=VALUES(url), description=VALUES(description);

