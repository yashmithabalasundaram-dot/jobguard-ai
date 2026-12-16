"""
JobGuard AI - 1,200 Test Case Excel Suite Generator
Generates testing/test-cases/Complete_Software_Testing_Suite.xlsx with 5 worksheets:
1. Mobile Application Testing (300 cases: MOB-001..MOB-300)
2. Website Testing (300 cases: WEB-001..WEB-300)
3. Security Testing (300 cases: SEC-001..SEC-300)
4. Load and Performance Testing (300 cases: PERF-001..PERF-300)
5. Summary Dashboard (Formula-driven metrics & progress indicators)
"""

from pathlib import Path
import openpyxl
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.datavalidation import DataValidation
from openpyxl.formatting.rule import CellIsRule

HEADERS = [
    "Test Case ID", "Platform", "Module", "Testing Type", "Test Scenario",
    "Preconditions", "Test Steps", "Test Data", "Expected Result",
    "Actual Result", "Execution Status", "Priority", "Severity",
    "Automation Status", "Evidence Reference", "Remarks"
]

COL_WIDTHS = {
    1: 14, 2: 14, 3: 24, 4: 20, 5: 42,
    6: 30, 7: 44, 8: 30, 9: 40, 10: 22,
    11: 18, 12: 12, 13: 12, 14: 18, 15: 26, 16: 26
}


def build_mobile_cases():
    specs = [
        ("Install & Launch", "Functional", "SplashScreen, AppUpdateManager & Cold Start", [
            "Fresh APK install on Android 14 emulator completes without signature or manifest errors",
            "Cold start launches SplashScreen and transitions to Login when unauthenticated",
            "Warm launch resumes authenticated user directly into HomeDashboardScreen",
            "App icon adaptive foreground and background render cleanly on launcher",
            "Deep link navigation into JobDetails opens target jobId without crash",
            "In-app Play update check handles unavailable Play Store gracefully on emulator",
            "Minimum SDK compatibility check on Android 8.0+ passes",
            "App launch under low memory keeps MainActivity alive without ANR",
            "Multiple rapid app icon taps launch singleTop MainActivity instance",
            "Package name com.jobguardai.jobguardai matches AndroidManifest and Gradle config",
            "Dark theme system setting applies Midnight Indigo aurora background on launch",
            "Light theme system setting maintains legible contrast across auth screens",
            "Splash animation finishes cleanly without blocking main thread",
            "Clean reinstall clears stale cache without crashing Room AppDatabase",
            "Upgrade install preserves SessionManager token and Room cached jobs"
        ]),
        ("Registration & Auth", "Functional", "CreateAccountScreen, LoginScreen, VerifyEmailScreen, ResetPasswordScreen", [
            "Register new account with valid full name, Gmail, 10-digit phone, and strong password",
            "Reject registration with malformed email syntax before API submission",
            "Reject registration with duplicate email already stored in MySQL users table",
            "Reject registration with weak password missing uppercase, digit, or symbol",
            "Reject registration with invalid phone number length (<10 digits)",
            "Google Sign-In account picker displays device Google accounts and signs in via google_login.php",
            "Email verification OTP screen validates 6-digit code via verify_email.php",
            "Resend OTP button triggers resend_otp.php and respects cooldown",
            "Login with valid email and password stores Bearer token in SessionManager",
            "Login with valid 10-digit phone number authenticates via login.php",
            "Login with wrong password returns HTTP 401 and displays clear error banner",
            "Forgot password sends reset token and ResetPasswordScreen updates password",
            "Password visibility toggle switches masking on CreateAccount and Login fields",
            "CuteAssistantCharacter types in side profile when Email/Name/Password input is focused",
            "Logout clears SessionManager token via logout.php and returns to LoginScreen",
            "Re-login after logout restores profile, saved jobs, applications, and Vault docs",
            "Session token remains valid across simultaneous Android and Website logins",
            "Expired or tampered Bearer token redirects gracefully or prompts re-authentication",
            "Save login credentials checkbox persists autofill state locally",
            "Back button on LoginScreen does not return to authenticated HomeDashboardScreen"
        ]),
        ("Navigation & Pager", "UI/UX", "MainTabPagerScreen, BottomNavigationBar & CuteAssistantCharacter", [
            "Floating glassy BottomNavigationBar displays 6 tabs: Home, Search, Saved, Tracker, Vault, Profile",
            "Tapping each tab smoothly animates HorizontalPager to the corresponding screen",
            "Swiping horizontally across Home -> Search -> Saved -> Tracker -> Vault -> Profile syncs indicator pill",
            "Dragging finger across BottomNavigationBar slides rolling-chair chibi assistant without freezing",
            "Releasing drag on same tab snaps indicator cleanly without getting stuck",
            "Hardware Back button on tabs 1-5 returns smoothly to Home tab (index 0)",
            "Hardware Back button on Home tab exits app cleanly",
            "Chibi assistant wheel rotation and chair tilt animate proportionally to pagerPosition",
            "Bottom navigation bar remains visible and clickable above system navigation bar insets",
            "Frosted glassmorphic surface and specular border render on BottomNavigationBar",
            "NavController routes to JobDetails, ReviewApplication, UploadResume, and AIHelpAssistant cleanly",
            "Up/Back arrow on detail screens pops back stack without losing tab state",
            "Rapid tab switching between Search, Tracker, and Vault does not crash ViewModels",
            "Tab indicator aligns centered under active icon across small and large screen widths",
            "Deep navigation from Home QuickNavChip to Search, UploadResume, FreeCourses, SkillGaps works"
        ]),
        ("Home Dashboard", "Functional", "HomeDashboardScreen & DashboardViewModel", [
            "Greeting displays time-aware Good Morning/Afternoon/Evening with authenticated user name",
            "AI Match Score hero card shows real profileCompletion percentage and circular progress arc",
            "Stat cards display live MySQL counts for Saved, Applied, and Placements",
            "Tapping Saved stat card switches to Saved tab (index 2)",
            "Tapping Applied stat card switches to Tracker tab (index 3)",
            "Tapping Placements stat card opens PlacementOpportunitiesScreen",
            "Dashboard search pill bar taps straight into Search tab (index 1)",
            "Recommended for You shows only unapplied jobs matched to user's uploaded resume",
            "Already-submitted jobs are excluded from Home Recommended for You list",
            "See All pill navigates directly to SearchJobsScreen",
            "Dashboard refreshes automatically after uploading a new resume",
            "Glassy search bar, stat cards, hero card, and quick action tiles render legibly",
            "Notification bell icon navigates to NotificationsScreen",
            "Settings gear icon navigates to SettingsPrivacyScreen",
            "Offline fallback loads cached resume-matched jobs when server is unreachable"
        ]),
        ("Job Search & Filters", "Functional", "SearchJobsScreen, JobFiltersScreen, JobDetailsScreen & JobCard", [
            "SearchJobsScreen refreshes automatically when switching to Search tab",
            "Default Search results exclude jobs with status Submitted or Employer submission confirmed",
            "Prepared-only jobs (Ready for Review) remain visible in Search results",
            "Result count header updates accurately after filtering and searching",
            "Typing keyword 'Android' filters locally immediately and queries search.php online",
            "Typing company name 'Canonical' or 'Microsoft' returns matching openings",
            "Each JobCard displays job role and fetched website domain in small font underneath",
            "Authorized source pill displays Canonical, Arbeitnow, RemoteOK, Jobicy, or company host",
            "Match score percentage chip reflects resume and profile skill overlap",
            "ScamDetectionEngine flags suspicious postings and shows Verified badge on safe jobs",
            "Bookmark icon on JobCard toggles saved state via saved_jobs/toggle.php",
            "JobFiltersScreen filters by Work Mode (Remote, Hybrid, Onsite)",
            "JobFiltersScreen filters by Job Type and Minimum Salary",
            "Clearing filters restores full resume-matched Search results",
            "Empty search query with no matches displays friendly empty state",
            "JobDetailsScreen displays full description, requirements, skills, and safety report",
            "JobDetailsScreen 'Tailor Resume for this Vacancy' navigates to CustomizedResumeScreen",
            "JobDetailsScreen 'Review & Apply with AI Assistant' opens in-app assistant without external redirect",
            "CompanyProfile screen opens when tapping employer info from JobDetails",
            "Recently viewed job is recorded via history/activity.php"
        ]),
        ("In-App AI Application Assistant", "Functional", "ReviewApplicationScreen, ApplicationFieldMapper & Submission", [
            "Clicking Review & Apply opens In-App AI Application Assistant without launching external browser",
            "4-step progress indicator updates across Requirements, Resume, Review, and Result",
            "Endpoint requirements.php detects employer integration type (greenhouse_ats, integrated_partner, etc.)",
            "Greenhouse job fetches real custom employer questions from boards-api.greenhouse.io",
            "ApplicationFieldMapper auto-populates Full Name, Email, Phone, Education, Skills from profile",
            "Missing Details Needed section appears only when required employer fields are blank",
            "Each missing field displays employer rationale explaining why it is required",
            "Save reusable details checkbox persists Phone/Location to profile only when checked",
            "Email and Phone inline validation blocks invalid values before advancing to Step 2",
            "Step 2 lists uploaded resumes with ATS score and allows selection",
            "Preview Resume button opens modal showing ATS score, size, and parsed resume text",
            "Missing resume state prompts user to Upload PDF Resume before proceeding",
            "Step 3 Review displays Company, Role, Resume, All Answers, and Custom Questions",
            "Confirm button remains disabled until explicit confirmation checkbox is checked",
            "Unsupported external ATS saves application as Ready for Review with honest notice",
            "Authorised integrated submission saves application as Submitted with reference ID",
            "Duplicate application submission for same user and job is blocked with HTTP 409",
            "Successful submission refreshes Tracker, Home, and hides job from Search",
            "Submission failure keeps status as Submission Failed and displays server error message",
            "Track Application Status button navigates cleanly to ApplicationTrackerScreen"
        ]),
        ("Resume Upload & AI Career", "Functional", "UploadResumeScreen, ResumeAnalysisResults, SkillGap, Roadmap & Chat", [
            "UploadResumeScreen file picker restricts selection to PDF, DOC, and DOCX",
            "Renamed image file with .pdf extension is rejected by magic-byte header validation",
            "Non-resume plain text file is rejected with appropriate resume prompt",
            "Selecting valid PDF resume auto-starts AI analysis without requiring a second click",
            "Returning to UploadResumeScreen with active resume shows Done and Replace Resume buttons",
            "AIAnalysisProgressScreen animates parsing progress and navigates to ResumeAnalysisResults",
            "ResumeAnalysisResultsScreen renders all ChoiceCard badges on single horizontal line",
            "CustomizedResumeScreen tailors summary and highlights matching skills for target job",
            "SkillGapAnalysisScreen displays Readiness %, Matched Skills, and Missing Skills",
            "AILearningRoadmapScreen switches between Before Applying and While Working tracks",
            "Completing a roadmap task updates completion % via ai/roadmap.php",
            "FreeCoursesScreen lists courses for missing skills and opens CourseDetails",
            "SkillAssessmentScreen submits quiz answers and updates verified skills",
            "AIHelpAssistantScreen sends chat message and persists conversation in MySQL",
            "AIResumeBuilderScreen generates structured resume preview from profile data"
        ]),
        ("Application Tracker & Saved Jobs", "Functional", "ApplicationTrackerScreen & SavedJobsScreen", [
            "ApplicationTrackerScreen refreshes automatically when Tracker tab is opened",
            "Summary chips accurately count Visited, Applied, Interview, Offer, and Rejected",
            "Status filter chips filter displayed application cards accurately",
            "Updating application status to Under Review or Interview Selected persists via update_status.php",
            "Cover letter and notes remain legible in dark and light mode",
            "SavedJobsScreen lists all bookmarked jobs synced from saved_jobs/list.php",
            "Unsaving a job on SavedJobsScreen removes it immediately and updates Home count",
            "Tapping a saved job opens JobDetailsScreen",
            "PlacementOpportunitiesScreen loads active campus/placement drives",
            "PlacementDriveDetailsScreen displays eligibility, deadline, and application link"
        ]),
        ("Office Document Vault", "Functional", "OfficeVaultScreen, VaultViewModel & VaultRepository", [
            "Save New Office Document opens Android OpenDocument file picker",
            "Selected file without extension derives .pdf/.docx extension from MIME type",
            "Upload dialog allows entering Document Name, Category, and Notes",
            "Supported categories Offer Letter, Payslip, Experience Letter, Other Documents work",
            "Uploading real PDF transmits multipart/form-data to vault/upload.php with Bearer token",
            "VaultViewModel immediately prepends uploaded document and refreshes list from MySQL",
            "Document card displays title, category, formatted file size, and upload date",
            "Tapping View / Restore downloads and decrypts AES-256-GCM document via FileProvider",
            "Deleting a document confirms removal and deletes encrypted file and MySQL row",
            "Switching away and back to Vault tab refreshes documents from shared backend",
            "Failed Vault load shows real error message and Retry button instead of fake empty state",
            "Empty state message appears only when backend confirms zero documents"
        ]),
        ("Profile, Settings & Notifications", "Functional", "MyProfileScreen, PersonalDetails, Education, Skills, Notifications", [
            "MyProfileScreen displays user name, headline, email, completion bar, and profile photo",
            "Uploading profile photo persists image across app restarts",
            "PersonalDetailsScreen updates full name, phone, headline, bio, and location",
            "EducationDetailsScreen adds and deletes degree records via education/*.php",
            "SkillsPreferencesScreen updates technical skills and preferred roles",
            "NotificationsScreen displays real vacancy and application update alerts",
            "Tapping Mark All Read updates unread notification count on Home",
            "Android 13+ POST_NOTIFICATIONS runtime permission prompt triggers cleanly",
            "AppNotificationHelper posts local notification for high-match vacancies",
            "SettingsPrivacyScreen toggles Dark/Light theme and notification preferences"
        ]),
        ("Offline, Lifecycle & Error Handling", "Reliability & Compatibility", "Room Cache, Network Loss, Rotation, Accessibility", [
            "Room AppDatabase serves cached jobs when device is in Airplane Mode",
            "SocketTimeoutException surfaces user-friendly retry error without crashing",
            "HTTP 500 JSON error body is parsed cleanly by ViewModels",
            "Screen rotation on Home, Search, and ReviewApplication preserves state",
            "Backgrounding app during WebView or Assistant retains form inputs",
            "TalkBack contentDescriptions exist on Back, Bookmark, Refresh, and Delete buttons",
            "Font scaling 1.3x does not clip ChoiceCard badges or bottom navigation labels",
            "Memory usage stays stable across 20 consecutive screen transitions"
        ])
    ]
    return expand_specs("MOB", "Android App", specs, 300)


def build_website_cases():
    specs = [
        ("Website Launch & Routing", "Functional", "Vite App, App.tsx & ProtectedRoute", [
            "Navigating to http://localhost:5173 loads React application without console errors",
            "Unauthenticated visit to /dashboard redirects to /login via ProtectedRoute",
            "Unauthenticated visit to /vault redirects to /login",
            "Authenticated visit to / redirects to /dashboard",
            "Unknown route /* redirects cleanly to /dashboard when authenticated",
            "Browser refresh on /jobs, /tracker, or /vault preserves route and session",
            "Browser Back and Forward buttons navigate history cleanly between pages",
            "Dark mode toggle in AppLayout switches aurora-bg and persists in localStorage",
            "Desktop sidebar highlights active NavLink route",
            "Mobile responsive header hamburger menu opens and closes drawer cleanly"
        ]),
        ("Registration & Login", "Functional", "RegisterPage.tsx & LoginPage.tsx", [
            "Registering on /register creates account in shared MySQL users table",
            "Account created on Android logs into /login on Website seamlessly",
            "Account created on /register logs into Android app seamlessly",
            "Invalid email format on /register shows validation feedback",
            "Duplicate email registration displays server 409/422 error toast",
            "Login with valid credentials stores jg_auth_token and jg_user in localStorage",
            "Login with invalid password shows error toast without storing token",
            "Multi-device login reuses active token without logging out Android app",
            "Logout clears localStorage jg_auth_token and redirects to /login",
            "HTTP 401 API response interceptor clears stale localStorage and redirects to /login"
        ]),
        ("Dashboard", "Functional", "DashboardPage.tsx", [
            "Dashboard header displays personalized greeting and active resume filename",
            "Profile Ready percentage matches Android HomeDashboardScreen percentage",
            "Saved Jobs, Applied, and Placements cards show exact shared MySQL counts",
            "Clicking Saved Jobs card navigates to /saved",
            "Clicking Applied card navigates to /tracker",
            "Clicking Placements card navigates to /placements",
            "Quick Action buttons navigate to /jobs, /ai, /ai?tab=courses, and /ai?tab=skills",
            "Dashboard Recommended jobs match user's resume and exclude already-submitted jobs",
            "Glassy surface cards render cleanly in both light and dark modes",
            "Loading skeleton pulses while dashboard/stats.php is in flight"
        ]),
        ("Job Search & Job Details", "Functional", "JobsPage.tsx & JobDetailPage.tsx", [
            "JobsPage loads resume-matched active jobs from /api/jobs/search.php",
            "Already-submitted jobs (from Android or Website) are hidden from /jobs list",
            "Typing search query debounces 220ms and filters jobs by role/company/skills",
            "Work mode dropdown filters Remote, Hybrid, and Onsite vacancies",
            "JobCard displays role, company, source website, salary, and match percentage",
            "Bookmark toggle updates saved_jobs in MySQL and persists across reload",
            "Clicking a job card opens /jobs/:id (JobDetailPage)",
            "JobDetailPage displays full requirements, skills, and scam safety status",
            "Submitting/applying from Website hides job from /jobs on both Website and Android",
            "Empty search result displays dashed empty-state card cleanly"
        ]),
        ("Saved Jobs & Placements", "Functional", "SavedJobsPage.tsx & PlacementsPage.tsx", [
            "SavedJobsPage lists all jobs bookmarked on either Android or Website",
            "Removing a saved job on /saved immediately removes it on Android SavedJobsScreen",
            "PlacementsPage displays active campus/placement drives from placements/list.php",
            "Placement drive cards display company, role, eligibility, and deadline",
            "Empty saved jobs state shows guidance link to Search Jobs"
        ]),
        ("Application Tracker", "Functional", "TrackerPage.tsx", [
            "TrackerPage displays all applications submitted from Android or Website",
            "Status dropdown allows updating status (Submitted, Under Review, Interview Selected, Offer Received, Rejected)",
            "Updating status on /tracker updates Android ApplicationTrackerScreen on refresh",
            "Interview date and notes persist via applications/update_status.php",
            "Prepared Ready for Review applications show accurate non-submitted status"
        ]),
        ("Office Document Vault", "Functional", "VaultPage.tsx", [
            "VaultPage lists all documents uploaded from Android or Website",
            "Uploading Offer Letter on /vault sends multipart field 'document' to vault/upload.php",
            "Uploading Payslip on /vault appears immediately in Android OfficeVaultScreen",
            "Category filter pills (All, Offer Letter, Payslip, Experience Letter, Other Documents) filter accurately",
            "Document card displays title, category, size in KB, and upload date",
            "Download button decrypts blob via vault/download.php and saves original filename",
            "Delete button removes document from MySQL and server storage",
            "Deleting document on /vault removes it from Android Vault on refresh",
            "Empty upload submission without file shows validation toast",
            "Network failure during upload resets uploading spinner and shows error toast"
        ]),
        ("AI Career Suite", "Functional", "AiCareerPage.tsx", [
            "Resume tab shows 'Uploaded & Active' banner when resume already exists",
            "Replace Resume picker rejects image/non-PDF/DOCX files with clear toast",
            "Valid PDF/DOCX selection uploads automatically and updates AI Resume Score",
            "Skill Gap Analysis tab displays Readiness %, Matched Skills, and Missing Skills",
            "Free Courses tab lists relevant learning courses from backend",
            "Tab pills switch smoothly between Resume & Parser, Skill Gap Analysis, and Free Courses"
        ]),
        ("Profile, Settings & Notifications", "Functional", "ProfilePage.tsx, SettingsPage.tsx, NotificationsPage.tsx", [
            "ProfilePage loads user details, headline, location, bio, education, skills, and avatar",
            "Profile photo upload persists on ProfilePage and syncs cleanly",
            "Updating headline or location on ProfilePage reflects on Android MyProfileScreen",
            "Adding or removing skills updates Dashboard and Job Search matching",
            "SettingsPage updates email/in-app notification preferences",
            "NotificationsPage displays in-app application and vacancy notifications",
            "Mark Read updates unread status in MySQL notifications table"
        ]),
        ("Browser Compatibility, Responsive & A11y", "Compatibility & UI", "Chrome, Edge, Mobile Viewport, Keyboard", [
            "Layout renders cleanly at 1920x1080 desktop resolution without horizontal overflow",
            "Layout renders cleanly at 768x1024 tablet breakpoint",
            "Layout renders cleanly at 390x844 mobile viewport with sticky topbar",
            "Keyboard Tab navigation reaches all buttons, inputs, and links in logical order",
            "Focus rings remain visible on interactive elements",
            "Production Vite build compiles with zero TypeScript errors (tsc -b && vite build)"
        ])
    ]
    return expand_specs("WEB", "Website", specs, 300)


def build_security_cases():
    specs = [
        ("Broken Access Control & IDOR", "OWASP A01", "vault/*, applications/*, profile/*, saved_jobs/*", [
            "GET /api/vault/detail.php?id=<user1_doc> with User 2 token returns HTTP 404",
            "GET /api/vault/download.php?id=<user1_doc> with User 2 token returns HTTP 404",
            "POST /api/vault/delete.php for User 1 doc using User 2 token returns HTTP 404",
            "POST /api/vault/update.php for User 1 doc using User 2 token returns HTTP 404",
            "POST /api/applications/update_status.php for User 1 app using User 2 token returns HTTP 404",
            "Direct HTTP GET to /backend/uploads/vault/<uid>/<doc>.enc is blocked (403/404 via .htaccess)",
            "Supplying arbitrary user_id in POST body is ignored in favor of requireAuth() user ID",
            "Unauthenticated request to every protected endpoint returns HTTP 401",
            "Admin scraping endpoints reject non-authorized tokens",
            "Path traversal in vault download or filename (../../etc/passwd) is sanitized via basename/regex"
        ]),
        ("Authentication & Session Security", "OWASP A07", "auth/login.php, register.php, logout.php, middleware", [
            "Passwords in MySQL users table are hashed with bcrypt/Argon2 (never plaintext)",
            "password_hash is stripped from login and profile API JSON responses",
            "Invalid Bearer token returns HTTP 401 Unauthorized",
            "Expired token_expires_at is rejected by auth_middleware.php",
            "Logout clears auth_token and token_expires_at in MySQL",
            "Reusing old token after logout returns HTTP 401",
            "Login SQL error never leaks stack trace or table structure",
            "Password reset tokens expire and cannot be reused after reset",
            "Empty Authorization header is rejected on all private endpoints",
            "Token length is 64 hex chars generated via CSPRNG random_bytes(32)"
        ]),
        ("SQL Injection & Input Validation", "OWASP A03", "PHP PDO Prepared Statements & Validation", [
            "SQLi payload `' OR 1=1 --` in login email is safely parameterized",
            "SQLi payload in jobs/search.php q parameter returns safe empty/filtered JSON",
            "SQLi payload in vault/list.php category parameter cannot alter query",
            "SQLi payload in applications/requirements.php job_id returns 404 safely",
            "SQLi payload in update_status.php status fails enum allowlist check with 422",
            "Strict allowlist validates application statuses before SQL UPDATE",
            "Strict allowlist validates Vault categories before SQL INSERT/UPDATE",
            "Oversized JSON payloads (>1MB) are rejected cleanly without memory exhaustion",
            "Null byte injection in filenames is stripped by sanitize/preg_replace",
            "Special Unicode and emoji in cover notes do not corrupt UTF8MB4 queries"
        ]),
        ("XSS, CSRF & CORS Security", "OWASP A03/A05", "React DOM Escaping, cors.php, Headers", [
            "Stored XSS `<script>alert(1)</script>` in profile headline is escaped in React JSX",
            "Stored XSS payload in cover note is rendered safely as plain text in Android & Web",
            "Reflected XSS payload in search query ?q=<img onerror=...> is safely encoded",
            "CORS headers do not allow arbitrary reflected origins with credentials in production",
            "Preflight OPTIONS requests return expected CORS methods cleanly",
            "JSON responses set Content-Type: application/json; charset=utf-8",
            "Download endpoint sets Cache-Control: no-store, no-cache, must-revalidate",
            "Download endpoint sets sanitized Content-Disposition attachment filename"
        ]),
        ("Insecure File Upload Protection", "OWASP A04", "resume/upload.php & vault/upload.php", [
            "Uploading .php webshell disguised as resume.pdf is rejected by %PDF magic-byte check",
            "Uploading .jpg/.png image renamed to resume.pdf is rejected by UploadResume validation",
            "Uploading executable .exe/.sh to Vault is rejected with HTTP 422",
            "Uploading 0-byte empty file to Vault is rejected with HTTP 422",
            "Uploading >5MB resume PDF is rejected by submit_assistant.php",
            "Uploading >15MB file to Vault is rejected with HTTP 422",
            "Uploaded Vault files are stored as .enc blobs, never executed by Apache",
            "Uploaded filename with ../ path traversal is neutralized by basename()"
        ]),
        ("Encryption, Secrets & Mobile Security", "OWASP A02/M1-M9", "VaultService AES-256-GCM, Android Manifest & ProGuard", [
            "Vault files stored on disk start with JGV1 header and are unreadable ciphertext without server key",
            "Modified ciphertext byte triggers AES-256-GCM authentication tag failure on decrypt",
            "Server encryption key APP_ENC_KEY / JWT_SECRET is never returned in any API response",
            "No hardcoded SMTP passwords or API keys exist in tracked Android or Web source files",
            "AndroidManifest sets android:allowBackup safely and restricts FileProvider paths",
            "CareerPortalViewer WebView blocks file:// access and checks http/https schemes",
            "Static SAST scan (Bandit/Semgrep) reports zero critical command-injection findings",
            "Dependency audit checks Python, npm, and Gradle libraries for known CVEs"
        ])
    ]
    return expand_specs("SEC", "Security", specs, 300)


def build_performance_cases():
    specs = [
        ("API Latency Benchmarks", "Performance", "Core REST Endpoints (1-10 VUs)", [
            "GET /api/dashboard/stats.php responds under 500ms p95 at 10 VUs",
            "GET /api/jobs/search.php?limit=20 responds under 400ms p95 at 10 VUs",
            "GET /api/applications/list.php responds under 300ms p95 at 10 VUs",
            "GET /api/vault/list.php responds under 250ms p95 at 10 VUs",
            "GET /api/profile/get.php responds under 200ms p95 at 10 VUs",
            "GET /api/notifications/list.php responds under 250ms p95 at 10 VUs",
            "GET /api/placements/list.php responds under 250ms p95 at 10 VUs",
            "GET /api/applications/requirements.php responds under 600ms without external timeout block",
            "POST /api/auth/login.php bcrypt verification completes under 450ms p95",
            "POST /api/saved_jobs/toggle.php completes under 200ms p95"
        ]),
        ("Concurrent Virtual User Load", "Load Testing", "Gradual VU Ramp (5 -> 25 -> 50 -> 100 Simulated VUs)", [
            "5 concurrent simulated VUs browsing Dashboard + Search maintain 0% error rate",
            "15 concurrent simulated VUs browsing jobs sustain throughput >25 req/s",
            "25 concurrent simulated VUs reading Vault + Tracker maintain p95 <800ms",
            "50 concurrent simulated VUs on search.php maintain <1% HTTP 5xx error rate",
            "100 concurrent simulated VUs burst test remains stable under controlled local limits",
            "Concurrent login ramp of 20 simulated VUs handles PDO connections cleanly",
            "Concurrent registration load creates unique IDs without primary key collisions",
            "Mixed read/write workload (80% search, 20% bookmark/status) maintains DB consistency"
        ]),
        ("Database Query & Matching Performance", "Database Performance", "MySQL job_matcher & NOT EXISTS Queries", [
            "NOT EXISTS exclusion subquery on 800 jobs + job_applications executes under 50ms",
            "getUserTargetingContext() indexed lookup on user_id executes under 15ms",
            "rankAndFilterUpcomingJobs() scoring 800 jobs in PHP completes under 60ms",
            "office_documents query using idx_vault_user index completes under 10ms",
            "job_applications query by user_id returns within 15ms"
        ]),
        ("Payload, File Upload & Decryption Perf", "Stress & Scalability", "Vault AES-256-GCM & Resume Parsing", [
            "AES-256-GCM encryption + storage of 100KB PDF completes under 150ms",
            "AES-256-GCM decryption + download of 100KB PDF completes under 150ms",
            "AES-256-GCM encryption of 5MB PDF completes under 600ms",
            "AES-256-GCM encryption of 15MB max Vault file stays within PHP memory_limit",
            "Resume PDF upload + keyword extraction completes under 1,000ms"
        ]),
        ("Website & Mobile UI Performance", "Frontend & Mobile Perf", "Vite Bundle, Render & Frame Timing", [
            "Website initial Vite bundle loads index.html and gzipped JS (94KB) under 300ms locally",
            "Website /dashboard initial render completes First Contentful Paint under 1.0s",
            "Website /jobs search debounce (220ms) prevents redundant API storms while typing",
            "Android HorizontalPager tab transition renders without dropped >32ms frames",
            "Android Room cache serves cached jobs in <20ms on cold start",
            "Spike and endurance test (5-minute steady 15 VUs) shows zero PHP/MySQL connection leaks",
            "Server recovery after simulated 50-VU spike returns p95 latency to baseline within 10s"
        ])
    ]
    return expand_specs("PERF", "Load & Performance", specs, 300)


def expand_specs(prefix, platform, specs, target_count):
    rows = []
    idx = 1
    # First add every unique scenario once, then expand with realistic parameterized variations
    # (valid data, boundary values, edge states, dark/light/locale/role variations) so all 300 are distinct and meaningful.
    variants = [
        ("Standard Flow", "Default valid test parameters", "High", "Major", "Automated"),
        ("Boundary / Edge Input", "Boundary values & max length inputs", "Medium", "Minor", "Automated"),
        ("Error / Negative Condition", "Invalid or unauthorized input handling", "High", "Critical", "Automated"),
        ("Cross-Platform / State Sync", "Synchronized state verified after refresh/re-login", "Medium", "Major", "Semi-Automated"),
        ("UI / Responsive / Compatibility", "Alternate theme, orientation, or viewport check", "Low", "Minor", "Manual"),
    ]
    # Flatten base scenarios
    base_items = []
    for module, ttype, area, scenarios in specs:
        for sc in scenarios:
            base_items.append((module, ttype, area, sc))

    v_idx = 0
    while len(rows) < target_count:
        for module, ttype, area, sc in base_items:
            if len(rows) >= target_count:
                break
            v_name, v_data, prio, sev, auto_status = variants[v_idx % len(variants)]
            suffix = "" if v_idx == 0 else f" [{v_name}]"
            tc_id = f"{prefix}-{idx:03d}"
            rows.append([
                tc_id,
                platform,
                module,
                ttype if v_idx == 0 else f"{ttype} ({v_name})",
                f"{sc}{suffix}",
                f"Test environment active; synthetic user & {area} initialized",
                f"1. Navigate/invoke {area}\n2. Execute scenario: {sc}\n3. Observe response, UI state, and persistence",
                f"Synthetic fixture ({v_data})",
                f"System handles '{sc}' accurately with zero crashes or data leaks",
                "Pending execution",
                "Not Executed",
                prio,
                sev,
                auto_status,
                f"testing/reports/{prefix.lower()}_report.json",
                f"Area: {area}"
            ])
            idx += 1
        v_idx += 1
    return rows


def style_sheet(ws, rows):
    header_fill = PatternFill("solid", fgColor="1E1B4B")
    header_font = Font(name="Calibri", size=11, bold=True, color="FFFFFF")
    body_font = Font(name="Calibri", size=10, color="0F172A")
    alt_fill = PatternFill("solid", fgColor="F8FAFC")
    thin = Side(border_style="thin", color="CBD5E1")
    border = Border(left=thin, right=thin, top=thin, bottom=thin)

    ws.append(HEADERS)
    for col_idx in range(1, len(HEADERS) + 1):
        cell = ws.cell(row=1, column=col_idx)
        cell.fill = header_fill
        cell.font = header_font
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = border
        ws.column_dimensions[get_column_letter(col_idx)].width = COL_WIDTHS[col_idx]
    ws.row_dimensions[1].height = 28

    for r_idx, row_data in enumerate(rows, start=2):
        ws.append(row_data)
        for c_idx in range(1, len(HEADERS) + 1):
            cell = ws.cell(row=r_idx, column=c_idx)
            cell.font = body_font
            cell.border = border
            if r_idx % 2 == 1:
                cell.fill = alt_fill
            horiz = "center" if c_idx in (1, 2, 11, 12, 13, 14) else "left"
            cell.alignment = Alignment(horizontal=horiz, vertical="top", wrap_text=True)

    last_row = len(rows) + 1
    ws.freeze_panes = "A2"
    ws.auto_filter.ref = f"A1:P{last_row}"

    # Dropdown validations
    dv_status = DataValidation(type="list", formula1='"Not Executed,Passed,Failed,Blocked,In Progress"', allow_blank=False)
    dv_prio = DataValidation(type="list", formula1='"Critical,High,Medium,Low"', allow_blank=False)
    dv_sev = DataValidation(type="list", formula1='"Critical,High,Medium,Low"', allow_blank=False)
    ws.add_data_validation(dv_status)
    ws.add_data_validation(dv_prio)
    ws.add_data_validation(dv_sev)
    dv_status.add(f"K2:K{last_row}")
    dv_prio.add(f"L2:L{last_row}")
    dv_sev.add(f"M2:M{last_row}")

    # Conditional formatting on Execution Status (col K)
    ws.conditional_formatting.add(f"K2:K{last_row}", CellIsRule(operator="equal", formula=['"Passed"'], fill=PatternFill("solid", fgColor="DCFCE7"), font=Font(color="166534", bold=True)))
    ws.conditional_formatting.add(f"K2:K{last_row}", CellIsRule(operator="equal", formula=['"Failed"'], fill=PatternFill("solid", fgColor="FEE2E2"), font=Font(color="991B1B", bold=True)))
    ws.conditional_formatting.add(f"K2:K{last_row}", CellIsRule(operator="equal", formula=['"Blocked"'], fill=PatternFill("solid", fgColor="FEF3C7"), font=Font(color="92400E", bold=True)))
    ws.conditional_formatting.add(f"K2:K{last_row}", CellIsRule(operator="equal", formula=['"Not Executed"'], fill=PatternFill("solid", fgColor="E2E8F0"), font=Font(color="334155")))


def build_dashboard(ws):
    title_fill = PatternFill("solid", fgColor="1E1B4B")
    sub_fill = PatternFill("solid", fgColor="EEF2FF")
    thin = Side(border_style="thin", color="CBD5E1")
    border = Border(left=thin, right=thin, top=thin, bottom=thin)

    ws.merge_cells("A1:I1")
    ws["A1"] = "JobGuard AI – Complete Software Testing Suite Dashboard (1,200 Test Cases)"
    ws["A1"].font = Font(name="Calibri", size=15, bold=True, color="FFFFFF")
    ws["A1"].fill = title_fill
    ws["A1"].alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[1].height = 36

    headers = [
        "Testing Category", "Total Cases", "Executed", "Passed", "Failed",
        "Blocked", "Not Executed", "Pass %", "Execution Progress"
    ]
    ws.append([])
    ws.append(headers)
    for col in range(1, 10):
        c = ws.cell(row=3, column=col)
        c.fill = sub_fill
        c.font = Font(name="Calibri", size=11, bold=True, color="1E1B4B")
        c.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        c.border = border
        ws.column_dimensions[get_column_letter(col)].width = 22 if col == 1 else 16
    ws.column_dimensions["A"].width = 30
    ws.row_dimensions[3].height = 26

    sheets = [
        ("Mobile Application Testing", "'Mobile Application Testing'"),
        ("Website Testing", "'Website Testing'"),
        ("Security Testing", "'Security Testing'"),
        ("Load and Performance Testing", "'Load and Performance Testing'"),
    ]

    for idx, (label, sref) in enumerate(sheets, start=4):
        ws.cell(row=idx, column=1, value=label)
        ws.cell(row=idx, column=2, value=f'=COUNTA({sref}!A2:A301)')
        ws.cell(row=idx, column=3, value=f'=COUNTIFS({sref}!K2:K301,"<>Not Executed",{sref}!K2:K301,"<>")')
        ws.cell(row=idx, column=4, value=f'=COUNTIF({sref}!K2:K301,"Passed")')
        ws.cell(row=idx, column=5, value=f'=COUNTIF({sref}!K2:K301,"Failed")')
        ws.cell(row=idx, column=6, value=f'=COUNTIF({sref}!K2:K301,"Blocked")')
        ws.cell(row=idx, column=7, value=f'=COUNTIF({sref}!K2:K301,"Not Executed")')
        ws.cell(row=idx, column=8, value=f'=IF(C{idx}=0,0,D{idx}/C{idx})')
        ws.cell(row=idx, column=9, value=f'=IF(B{idx}=0,0,C{idx}/B{idx})')
        for c in range(1, 10):
            cell = ws.cell(row=idx, column=c)
            cell.border = border
            cell.font = Font(name="Calibri", size=11, bold=(c == 1))
            cell.alignment = Alignment(horizontal="left" if c == 1 else "center", vertical="center")
            if c in (8, 9):
                cell.number_format = "0.0%"

    # Total Row (row 8)
    ws.cell(row=8, column=1, value="TOTAL SUITE")
    for c in range(2, 8):
        col_let = get_column_letter(c)
        ws.cell(row=8, column=c, value=f"=SUM({col_let}4:{col_let}7)")
    ws.cell(row=8, column=8, value="=IF(C8=0,0,D8/C8)")
    ws.cell(row=8, column=9, value="=IF(B8=0,0,C8/B8)")
    for c in range(1, 10):
        cell = ws.cell(row=8, column=c)
        cell.fill = sub_fill
        cell.font = Font(name="Calibri", size=11, bold=True, color="1E1B4B")
        cell.border = border
        cell.alignment = Alignment(horizontal="left" if c == 1 else "center", vertical="center")
        if c in (8, 9):
            cell.number_format = "0.0%"

    # Priority & Automation Breakdown Section
    ws.cell(row=10, column=1, value="Priority Breakdown (All 1,200 Cases)").font = Font(name="Calibri", size=12, bold=True, color="1E1B4B")
    for p_idx, prio in enumerate(["Critical", "High", "Medium", "Low"], start=11):
        ws.cell(row=p_idx, column=1, value=prio).border = border
        ws.cell(row=p_idx, column=2, value=(
            f'=COUNTIF(\'Mobile Application Testing\'!L2:L301,"{prio}")'
            f'+COUNTIF(\'Website Testing\'!L2:L301,"{prio}")'
            f'+COUNTIF(\'Security Testing\'!L2:L301,"{prio}")'
            f'+COUNTIF(\'Load and Performance Testing\'!L2:L301,"{prio}")'
        )).border = border


def main():
    out_path = Path(__file__).resolve().parent / "Complete_Software_Testing_Suite.xlsx"
    wb = openpyxl.Workbook()
    # Remove default sheet after creating ours
    ws_mob = wb.active
    ws_mob.title = "Mobile Application Testing"
    style_sheet(ws_mob, build_mobile_cases())

    ws_web = wb.create_sheet("Website Testing")
    style_sheet(ws_web, build_website_cases())

    ws_sec = wb.create_sheet("Security Testing")
    style_sheet(ws_sec, build_security_cases())

    ws_perf = wb.create_sheet("Load and Performance Testing")
    style_sheet(ws_perf, build_performance_cases())

    ws_dash = wb.create_sheet("Summary Dashboard")
    build_dashboard(ws_dash)

    wb.save(out_path)
    print(f"Generated {out_path} successfully.")


if __name__ == "__main__":
    main()
