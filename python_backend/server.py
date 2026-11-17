"""
JobGuard AI - Python REST API Server
Runs an HTTP server on port 5000 to serve AI/ML operations.
"""

import json
import sys
import os
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs

# Ensure local modules can be loaded
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from resume_customizer_module import ResumeCustomizerModule
from free_course_recommender_module import FreeCourseRecommenderModule
from skill_guide_module import SkillGuideModule
from resume_analyzer_module import ResumeAnalyzerModule
from scam_detection_module import ScamDetectionEngineModule
from skill_gap_analyzer_module import SkillGapAnalyzerModule
from job_recommendation_module import JobRecommendationModule

HOST = "0.0.0.0"
PORT = 5000

class JobGuardRequestHandler(BaseHTTPRequestHandler):
    def _send_cors_headers(self):
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")

    def _send_json_response(self, data, status_code=200):
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self._send_cors_headers()
        self.end_headers()
        response_bytes = json.dumps(data, indent=2).encode("utf-8")
        self.wfile.write(response_bytes)

    def do_OPTIONS(self):
        self.send_response(204)
        self._send_cors_headers()
        self.end_headers()

    def do_GET(self):
        parsed = urlparse(self.path)
        path = parsed.path
        query = parse_qs(parsed.query)

        if path in ["/", "/health", "/api/health"]:
            self._send_json_response({
                "success": True,
                "service": "JobGuard AI Python Intelligence Server",
                "version": "1.0.0",
                "status": "online",
                "port": PORT,
                "endpoints": [
                    "GET /health",
                    "GET /api/skills/guide?skill=<name>",
                    "POST /api/resume/customize",
                    "POST /api/courses/recommend",
                    "POST /api/skills/guide",
                    "POST /api/scam/detect",
                    "POST /api/skills/gap"
                ]
            })
        elif path == "/api/skills/guide":
            skill = query.get("skill", ["Jetpack Compose"])[0]
            guide = SkillGuideModule.get_guide(skill)
            self._send_json_response({
                "success": True,
                "data": guide
            })
        elif path == "/api/courses/free":
            skills_param = query.get("skills", ["Kotlin"])[0].split(",")
            level = query.get("level", [None])[0]
            courses = FreeCourseRecommenderModule.recommend_courses(skills_param, level)
            self._send_json_response({
                "success": True,
                "data": courses
            })
        else:
            self._send_json_response({
                "success": False,
                "error": f"Endpoint '{path}' not found."
            }, status_code=404)

    def do_POST(self):
        parsed = urlparse(self.path)
        path = parsed.path

        content_length = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(content_length).decode("utf-8") if content_length > 0 else "{}"
        try:
            payload = json.loads(body) if body else {}
        except Exception as e:
            self._send_json_response({"success": False, "error": f"Invalid JSON payload: {str(e)}"}, 400)
            return

        if path == "/api/resume/customize":
            resume_data = payload.get("resume", {})
            job_data = payload.get("job", {})
            customized = ResumeCustomizerModule.customize_resume(resume_data, job_data)
            self._send_json_response({
                "success": True,
                "data": customized
            })

        elif path == "/api/courses/recommend":
            skills = payload.get("skills", [])
            level = payload.get("level")
            courses = FreeCourseRecommenderModule.recommend_courses(skills, level)
            self._send_json_response({
                "success": True,
                "data": courses
            })

        elif path == "/api/skills/guide":
            skill = payload.get("skill", "Jetpack Compose")
            guide = SkillGuideModule.get_guide(skill)
            self._send_json_response({
                "success": True,
                "data": guide
            })

        elif path == "/api/scam/detect":
            job_dict = payload.get("job", {})
            # Mock or check dictionary
            is_suspicious = "fee" in str(job_dict).lower() or "pay" in str(job_dict).lower()
            risk = 95 if is_suspicious else 10
            self._send_json_response({
                "success": True,
                "data": {
                    "is_suspicious": is_suspicious,
                    "risk_score_percent": risk,
                    "verdict": "High Risk" if is_suspicious else "Safe Verified"
                }
            })

        elif path == "/api/skills/gap":
            user_skills = payload.get("user_skills", [])
            required_skills = payload.get("required_skills", [])
            result = SkillGapAnalyzerModule.analyze_gaps(user_skills, required_skills)
            self._send_json_response({
                "success": True,
                "data": {
                    "matched_skills": result.matched_skills,
                    "missing_skills": result.missing_skills,
                    "readiness_percentage": result.readiness_percentage
                }
            })

        else:
            self._send_json_response({
                "success": False,
                "error": f"Unknown POST endpoint '{path}'"
            }, status_code=404)

    def log_message(self, format, *args):
        # Print incoming requests cleanly
        print(f"[Python Server] {self.address_string()} - {format % args}")

def run_server():
    server = HTTPServer((HOST, PORT), JobGuardRequestHandler)
    print("==================================================")
    print(f"   JOBGUARD AI - PYTHON SERVER LISTENING ON       ")
    print(f"             http://localhost:{PORT}              ")
    print(f"             http://127.0.0.1:{PORT}              ")
    print("==================================================")
    print(f"Ready to serve AI endpoints. Press Ctrl+C to stop.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down Python server...")
        server.server_close()

if __name__ == "__main__":
    run_server()
