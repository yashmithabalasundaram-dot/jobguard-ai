# JobGuard AI – Complete Software Testing, Security & Performance Framework

## 1. Testing Architecture
```text
testing/
├── mobile/          # Android API + ADB/Appium/Gradle test suites & Page Objects
├── website/         # Playwright TypeScript E2E + Vite/API integration tests
├── security/        # OWASP API security suite, Bandit, Semgrep & ZAP baseline configs
├── performance/     # k6, Locust, and controlled Python concurrent benchmark runner
├── test-data/       # Synthetic test fixtures (zero production PII or secrets)
├── documentation/   # Initial architecture summary & defect logs
├── test-cases/      # Complete_Software_Testing_Suite.xlsx (1,200 test cases) + generator
└── README.md
```

## 2. Prerequisites & Setup
- **Python 3.11+:** `pip install openpyxl pytest requests pyyaml bandit locust`
- **Node.js 22+ (for Website & Playwright):** `npm install` inside `web-app/` and `npm install -D @playwright/test`
- **Android / Gradle:** JDK 17 + Android SDK + `.\gradlew.bat`
- **Local Backend:** Apache + PHP 8.0 + MySQL (`jobguard_ai`) running on `http://127.0.0.1/jobguard_ai/backend/api`

## 3. Running Tests
- **Mobile Unit Tests & APK Build:**
  `.\gradlew.bat testDebugUnitTest assembleDebug`
- **Mobile E2E + API + ADB Suite:**
  `pytest testing/mobile/tests/test_mobile_e2e.py --junitxml=testing/mobile/reports/mobile_junit.xml`
- **Website Integration Suite:**
  `pytest testing/website/tests/test_web_integration.py --junitxml=testing/website/reports/web_integration_junit.xml`
- **Website Playwright E2E:**
  `npx playwright test --config=testing/website/config/playwright.config.ts`
- **Security & OWASP API Suite:**
  `pytest testing/security/scanners/test_owasp_security.py --junitxml=testing/security/reports/security_junit.xml`
- **Controlled Performance Benchmark (1 -> 5 -> 15 VUs):**
  `python testing/performance/scripts/run_perf_benchmark.py`
  *(Or with k6: `k6 run testing/performance/scenarios/k6_load_test.js`, or Locust: `locust -f testing/performance/scenarios/locustfile.py`)*

## 4. Excel Test Case Management (1,200 Cases)
- Workbook: [Complete_Software_Testing_Suite.xlsx](test-cases/Complete_Software_Testing_Suite.xlsx)
- Regenerate anytime via: `python testing/test-cases/generate_test_suite.py`
- Worksheets: **Mobile Application Testing (300)**, **Website Testing (300)**, **Security Testing (300)**, **Load and Performance Testing (300)**, **Summary Dashboard (formula-driven)**.

## 5. GitHub Actions Workflows
- `.github/workflows/mobile-tests.yml` — Gradle unit tests + debug APK build on push/PR/dispatch.
- `.github/workflows/website-tests.yml` — Web build & syntax verification on push/PR/dispatch.
- `.github/workflows/security-tests.yml` — Bandit SAST + static secret checks on push/PR; full OWASP API scan via `workflow_dispatch`.
- `.github/workflows/performance-tests.yml` — Controlled load test via `workflow_dispatch` with staging URL input.

## 6. Known Limitations
- GitHub-hosted `ubuntu-latest` runners do not have local XAMPP/MySQL or a physical Android device attached; full API/DB, Vault, and ADB emulator tests execute against local/staging environments or self-hosted runners.
- Heavy active ZAP/k6 scans should only be triggered manually (`workflow_dispatch`) against authorized staging/local environments.
