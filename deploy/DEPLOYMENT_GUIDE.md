# JobGuard AI – Production Cloud Deployment & Play Store Guide

## 1. Hosting & Resource Requirements (Estimated)
- **Cloud VPS / Compute:** Ubuntu 22.04+ LTS, **2 vCPU, 4 GB RAM, 40 GB SSD** (minimum to run MySQL 8, PHP 8.2-Apache, Nginx, and Python FastAPI + ML/NLP libraries smoothly).
- **Domain & DNS:** One domain (e.g., `jobguardai.com` + `api.jobguardai.com` A record pointing to your VPS public IP).
- **TLS / HTTPS:** Free SSL certificate via Let's Encrypt (`certbot`).
- **SMTP Provider:** Gmail App Password, Amazon SES, Brevo, or Mailgun for OTP/application confirmation emails.

## 2. Backend Cloud Deployment Steps
1. Provision an Ubuntu 22.04+ VPS and install Docker + Docker Compose + Certbot.
2. Clone the repository onto the VPS:
   ```bash
   git clone https://github.com/yashmithabalasundaram-dot/jobguard-ai.git
   cd jobguard-ai
   ```
3. Create `deploy/.env.production` from `deploy/.env.production.example` and populate strong secrets (`openssl rand -hex 32`).
4. Update `server_name` and certificate paths in `deploy/nginx/jobguard.conf` with your real domain, and obtain an SSL certificate:
   ```bash
   sudo certbot certonly --standalone -d api.yourdomain.com
   ```
5. Start the production stack (configured with `restart: always` so all services auto-restart after server reboots):
   ```bash
   cd deploy
   docker compose -f docker-compose.prod.yml --env-file .env.production up -d --build
   ```
6. Verify health:
   - `https://api.yourdomain.com/jobguard_ai/backend/api/jobs/search.php`
   - `https://api.yourdomain.com/ai/health`

## 3. Android Signed Release AAB Generation (Google Play Store)
1. Create a release keystore **outside** the Git repository (never commit `.jks` or passwords):
   ```powershell
   keytool -genkey -v -keystore C:\Users\YourUser\jobguard-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jobguard
   ```
2. Set signing credentials in your user-level `~/.gradle/gradle.properties` (never in the project repo) or environment variables:
   ```properties
   JOBGUARD_STORE_FILE=C:/Users/YourUser/jobguard-release.jks
   JOBGUARD_STORE_PASSWORD=your_store_password
   JOBGUARD_KEY_ALIAS=jobguard
   JOBGUARD_KEY_PASSWORD=your_key_password
   PROD_API_URL=https://api.yourdomain.com/jobguard_ai/backend/api/
   ```
3. Build the signed Android App Bundle (`.aab`):
   ```powershell
   .\gradlew.bat bundleRelease -PPROD_API_URL=https://api.yourdomain.com/jobguard_ai/backend/api/
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`
