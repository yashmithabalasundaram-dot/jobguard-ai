# JobGuard AI – Initial Project Architecture Summary

## 1. Detected Technology Stack
- **Mobile Application (Android):** Kotlin, Jetpack Compose, Material 3, MVVM + Repository pattern, Retrofit 2 + OkHttp + Gson, Room SQLite (`AppDatabase` v5), Gradle (`com.jobguardai.jobguardai`).
  - Existing tests preserved: `app/src/test/java/com/jobguardai/jobguardai/ExampleUnitTest.kt`, `app/src/androidTest/java/com/jobguardai/jobguardai/ExampleInstrumentedTest.kt`.
- **Web Application (`web-app/`):** React 18, TypeScript, Vite 5, Tailwind CSS, Axios, React Router v6 (`http://localhost:5173`, proxying `/api` to PHP backend).
- **Backend REST API (`backend/`):** PHP 8.0.30 REST endpoints (`auth/`, `jobs/`, `saved_jobs/`, `applications/`, `resume/`, `vault/`, `profile/`, `education/`, `skills/`, `notifications/`, `placements/`, `ai/`, `dashboard/`).
- **Database:** MySQL / MariaDB (`jobguard_ai`) accessed via PHP PDO prepared statements.
- **AI / Data Services (`python_backend/`, `ai_service/`):** Python 3.11 rule-based NLP, job cleaning, and resume parsing helpers.

## 2. Git Repositories
- **Main Repository (Android + Backend + Testing):** `https://github.com/yashmithabalasundaram-dot/jobguard-ai.git` (branch `main`)
- **Website Repository (`web-app/`):** `https://github.com/yashmithabalasundaram-dot/Jobguard-AI-Website.git` (branch `main`)

## 3. Authentication & Authorization
- Bearer token authentication (`Authorization: Bearer <token>`) validated by `backend/middleware/auth_middleware.php` (`requireAuth()`).
- Passwords hashed with `password_hash()` / verified with `password_verify()`.
- All user-owned resources (`office_documents`, `job_applications`, `resumes`, `saved_jobs`, `notifications`, `user_profiles`) are strictly scoped by authenticated `user_id`.
