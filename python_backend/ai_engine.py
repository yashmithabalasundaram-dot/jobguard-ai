"""
JobGuard AI - Unified Python AI/ML Engine
Allows running AI workflows via CLI or Python script.
"""

import sys
import json
import argparse
from resume_analyzer_module import ResumeAnalyzerModule
from resume_customizer_module import ResumeCustomizerModule
from free_course_recommender_module import FreeCourseRecommenderModule
from skill_guide_module import SkillGuideModule
from scam_detection_module import ScamDetectionEngineModule

def main():
    parser = argparse.ArgumentParser(description="JobGuard AI Python Engine")
    parser.add_argument("--action", required=True, help="Action to execute")
    parser.add_argument("--input", default="{}", help="JSON input data")
    parser.add_argument("--input_file", default="", help="Path to JSON input file")
    args = parser.parse_args()

    input_data = {}
    if args.input_file:
        try:
            with open(args.input_file, "r", encoding="utf-8") as f:
                input_data = json.load(f)
        except Exception as e:
            print(json.dumps({"success": False, "error": f"Failed to read input_file: {str(e)}"}))
            sys.exit(1)
    else:
        try:
            input_data = json.loads(args.input)
        except Exception as e:
            print(json.dumps({"success": False, "error": f"Invalid JSON: {str(e)}"}))
            sys.exit(1)

    action = args.action

    if action == "analyze_resume":
        text = input_data.get("text", "")
        file_name = input_data.get("file_name", "Resume.pdf")
        res = ResumeAnalyzerModule.analyze_resume_text(text, file_name, "/docs/resume.pdf")
        print(json.dumps({"success": True, "data": res.to_dict()}))

    elif action == "customize_resume":
        user_id = input_data.get("user_id", "user_1")
        original_resume = input_data.get("original_resume", {})
        job = input_data.get("job", {})
        customized = ResumeCustomizerModule.customize_resume(user_id, original_resume, job)
        cover_letter = ResumeCustomizerModule.generate_cover_letter(user_id, customized, job, input_data.get("user_name", "Applicant"))
        print(json.dumps({
            "success": True,
            "data": {
                "customized_resume": customized.to_dict(),
                "cover_letter": cover_letter.to_dict()
            }
        }))

    elif action == "recommend_free_courses":
        missing_skills = input_data.get("missing_skills", [])
        courses = FreeCourseRecommenderModule.recommend_for_skill_gaps(missing_skills)
        print(json.dumps({
            "success": True,
            "data": [c.to_dict() for c in courses]
        }))

    elif action == "get_skill_guide":
        skill_name = input_data.get("skill_name", "Hilt DI")
        guide = SkillGuideModule.get_guide(skill_name)
        print(json.dumps({
            "success": True,
            "data": guide
        }))

    else:
        print(json.dumps({"success": False, "error": f"Unknown action: {action}"}))
        sys.exit(1)

if __name__ == "__main__":
    main()
