import os
import json
import re
from google import genai
from google.genai import types
from google.genai import errors
from dotenv import load_dotenv
from fpdf import FPDF

load_dotenv(dotenv_path='c:/Users/mahamed/OneDrive/Documents/GitHub/job_screening_platform/.env')

def safe_str(s):
    if not s:
        return ""
    if not isinstance(s, str):
        s = str(s)
    # Replace common unicode characters that have latin-1 equivalents or simple replacements
    replacements = {
        '\u2013': '-', # en-dash
        '\u2014': '-', # em-dash
        '\u2018': "'", # left single quote
        '\u2019': "'", # right single quote
        '\u201c': '"', # left double quote
        '\u201d': '"', # right double quote
        '\u2022': '*', # bullet point
        '\u20ac': 'EUR', # euro symbol
        '\u20a8': 'Rs', # rupee symbol
        '\u201a': ',', # single low-9 quotation mark
        '\u201e': '"', # double low-9 quotation mark
        '\u2026': '...', # ellipsis
    }
    for k, v in replacements.items():
        s = s.replace(k, v)
    return s.encode('latin-1', 'replace').decode('latin-1')

def generate_career_report(resume_text, job_title, job_desc, required_skills_str, companies_list):
    """
    Generates a complete Career Intelligence Report.
    First tries to call Gemini AI using the official SDK.
    If that fails or daily quota is exceeded, falls back to a high-quality heuristic analyzer.
    """
    api_key = os.environ.get("GEMINI_API_KEY")
    
    if api_key:
        try:
            print("[Career Intelligence] Calling Gemini API for analysis...")
            client = genai.Client()
            
            prompt = f"""
            You are an advanced Career Intelligence AI. Analyze the candidate's resume against the target job.
            
            JOB DETAILS:
            - Title: {job_title or "Software Engineer"}
            - Description: {job_desc or "Not specified"}
            - Required Skills: {required_skills_str or "Not specified"}
            
            CANDIDATE RESUME CONTENT:
            {resume_text}
            
            COMPANIES FOR COMPATIBILITY (Calculate a compatibility score between 50 and 98 for each, reflecting how well this resume matches their typical standards):
            {', '.join(companies_list)}
            
            Provide a complete analysis in JSON format. Do not return any other text, markdown formatting, or HTML wrapper. Return ONLY the JSON object.
            
            The JSON structure must match this schema exactly:
            {{
              "resume_match_score": {{
                "overall": 85,
                "technical_skills": 90,
                "projects": 80,
                "education": 75,
                "experience": 85
              }},
              "skill_gap": {{
                "matched_skills": ["Python", "Flask"],
                "missing_skills": ["Docker", "AWS"],
                "recommended_skills": ["React", "System Design"]
              }},
              "company_compatibility": [
                {{"company_name": "Google", "compatibility_score": 75}}
              ],
              "interview_readiness": {{
                "programming": 80,
                "project": 80,
                "communication": 85,
                "problem_solving": 75,
                "overall": 80
              }},
              "learning_roadmap": [
                {{"week": "Week 1", "topic": "Docker Basics", "details": "Understand containers, write Dockerfiles, build images."}},
                {{"week": "Week 2", "topic": "REST API Practice", "details": "Create endpoints, learn HTTP methods, routing."}},
                {{"week": "Week 3", "topic": "Cloud Deployment", "details": "Host application on Render or AWS EC2."}},
                {{"week": "Week 4", "topic": "Mock Interviews", "details": "Practice coding challenges and behavioral questions."}}
              ],
              "recruiter_explanation": {{
                "suitability": "Candidate is highly suitable for backend roles but needs some DevOps exposure.",
                "strengths": ["Solid Python/Flask knowledge", "Good web development projects"],
                "weaknesses": ["No containerization skills shown", "Lacks cloud deployment experience"],
                "improvement_areas": ["Learn Docker", "Deploy web apps to cloud providers"],
                "recommendation_reason": "Candidate has a strong foundation and can easily upskill in missing tools within a few weeks."
              }},
              "interview_questions": {{
                "technical": ["What is a decorator in Python?", "How do you handle sessions in Flask?", "Explain database index usage."],
                "programming": ["Write a function to check if a string is a palindrome.", "Implement binary search in Python."],
                "projects": ["How did you implement the database architecture in your Flask app?", "What was the most challenging technical part of your projects?"],
                "hr": ["Why do you want to work here?", "Tell us about a time you solved a conflict in a team."],
                "problem_solving": ["How would you scale a web application handling 100k requests daily?", "Explain how you debug memory leaks in Python."]
              }},
              "career_summary": "The candidate has a solid backend background with Python and Flask. They show good projects and education credentials. By learning containerization and cloud tools, they will be a premium fit."
            }}
            """
            
            response = client.models.generate_content(
                model='gemini-2.0-flash',
                contents=prompt,
                config=types.GenerateContentConfig(
                    response_mime_type="application/json",
                ),
            )
            
            # Clean response text just in case (removing markdown wrappers)
            text_resp = response.text.strip()
            if text_resp.startswith("```json"):
                text_resp = text_resp[7:]
            if text_resp.endswith("```"):
                text_resp = text_resp[:-3]
            text_resp = text_resp.strip()
            
            report_data = json.loads(text_resp)
            print("[Career Intelligence] Successfully parsed Gemini API response.")
            return report_data
        except Exception as e:
            print(f"[Career Intelligence] API call failed: {e}. Falling back to Heuristic Engine.")
            
    return _heuristic_career_report(resume_text, job_title, job_desc, required_skills_str, companies_list)

def _heuristic_career_report(resume_text, job_title, job_desc, required_skills_str, companies_list):
    """
    High-quality Heuristic Fallback Analysis.
    Performs case-insensitive skill matching and keyword inspection.
    """
    resume_lower = resume_text.lower()
    
    # 1. Parse Required Skills
    req_skills = []
    if required_skills_str:
        req_skills = [s.strip() for s in required_skills_str.replace(',', ';').split(';') if s.strip()]
    
    if not req_skills:
        req_skills = ["Python", "Flask", "SQL", "HTML", "CSS", "JavaScript"]
        
    # 2. Compute Matched and Missing Skills
    matched = []
    missing = []
    for skill in req_skills:
        # Check matching using case insensitive search
        if re.search(r'\b' + re.escape(skill.lower()) + r'\b', resume_lower) or skill.lower() in resume_lower:
            matched.append(skill)
        else:
            missing.append(skill)
            
    # If match results are empty, populate mock match to prevent empty views
    if not matched:
        matched = [req_skills[0]] if req_skills else ["Python"]
        if req_skills[0] in missing:
            missing.remove(req_skills[0])
            
    # 3. Generate Recommended Skills
    tech_stack_recommendations = {
        "frontend": ["React", "TypeScript", "Tailwind CSS", "Next.js", "Redux"],
        "backend": ["Docker", "Kubernetes", "AWS", "Redis", "PostgreSQL", "FastAPI"],
        "fullstack": ["React", "Docker", "AWS", "Node.js", "TypeScript"],
        "data": ["Pandas", "Scikit-Learn", "SQL", "PowerBI", "TensorFlow"],
    }
    
    title_lower = (job_title or "").lower()
    recommendations = []
    if "front" in title_lower or "ui" in title_lower or "design" in title_lower:
        recommendations = tech_stack_recommendations["frontend"]
    elif "back" in title_lower or "server" in title_lower or "api" in title_lower:
        recommendations = tech_stack_recommendations["backend"]
    elif "data" in title_lower or "ml" in title_lower or "ai" in title_lower or "analyst" in title_lower:
        recommendations = tech_stack_recommendations["data"]
    else:
        recommendations = tech_stack_recommendations["fullstack"]
        
    recommended_skills = [r for r in recommendations if r not in matched][:4]
    if not recommended_skills:
        recommended_skills = ["System Design", "CI/CD Pipelines", "Docker", "Git"]

    # 4. Score Resume
    match_ratio = len(matched) / len(req_skills) if req_skills else 0.75
    tech_skills_score = int(50 + match_ratio * 45)
    tech_skills_score = min(98, max(55, tech_skills_score))
    
    # Estimate projects based on keywords
    project_keywords = ["project", "developed", "built", "implemented", "portfolio", "github", "deployed"]
    project_hits = sum(1 for kw in project_keywords if kw in resume_lower)
    projects_score = min(96, 65 + project_hits * 5)
    
    # Estimate education based on keywords
    edu_keywords = ["bachelor", "master", "degree", "b.s", "m.s", "university", "college", "education", "btech", "mtech", "bca", "mca"]
    has_edu = any(kw in resume_lower for kw in edu_keywords)
    education_score = 85 if has_edu else 70
    
    # Estimate experience based on keywords
    exp_keywords = ["experience", "internship", "work", "year", "professional", "job", "senior", "junior"]
    exp_hits = sum(1 for kw in exp_keywords if kw in resume_lower)
    experience_score = min(95, 60 + exp_hits * 6)
    
    overall_score = int(0.4 * tech_skills_score + 0.2 * projects_score + 0.1 * education_score + 0.3 * experience_score)
    overall_score = min(98, max(50, overall_score))

    # 5. Company Compatibility
    company_compatibility = []
    base_compatibility = {
        "Google": max(50, overall_score - 7),
        "Amazon": max(50, overall_score - 4),
        "Microsoft": max(50, overall_score - 3),
        "Zoho": min(98, overall_score + 6),
        "Freshworks": min(98, overall_score + 4),
        "Intuit": min(98, overall_score + 2),
        "PhonePe": min(98, overall_score + 1),
        "Uber": max(50, overall_score - 5),
        "Meta": max(50, overall_score - 6),
        "Apple": max(50, overall_score - 8)
    }
    
    for c in companies_list:
        if c in base_compatibility:
            score = base_compatibility[c]
        else:
            # Deterministic hash score based on company name
            offset = sum(ord(char) for char in c) % 15 - 7
            score = min(98, max(50, overall_score + offset))
        company_compatibility.append({
            "company_name": c,
            "compatibility_score": score
        })
        
    # Sort by compatibility high to low
    company_compatibility.sort(key=lambda x: x["compatibility_score"], reverse=True)

    # 6. Interview Readiness
    programming = min(98, max(50, tech_skills_score - 4))
    project_readiness = projects_score
    communication = 82 if "communication" in resume_lower or "team" in resume_lower else 75
    problem_solving = min(98, max(50, tech_skills_score - 6))
    overall_readiness = int((programming + project_readiness + communication + problem_solving) / 4)

    # 7. Personalized Learning Roadmap
    learning_roadmap = []
    roadmap_topics = missing + recommended_skills + ["System Architecture", "Mock Interviews"]
    roadmap_topics = [t for t in roadmap_topics if t not in matched]
    
    # Default timeline
    weeks = ["Week 1", "Week 2", "Week 3", "Week 4"]
    default_roadmap_details = [
        ("Learn {} Fundamentals", "Understand basic principles, core syntaxes, and set up your local development workspace."),
        ("Build Intermediate Projects with {}", "Create micro-applications, practice layouts/endpoints, and handle simple states."),
        ("Integrate {} and Deploy", "Incorporate database connectivity, REST APIs, or backend routes, and deploy the application online."),
        ("Optimize Portfolio & {}", "Solve DSA coding challenges, refine github files, and perform simulated mock interview sessions.")
    ]
    
    for i, week in enumerate(weeks):
        topic = roadmap_topics[i] if i < len(roadmap_topics) else "Industry Toolchains"
        verb, desc = default_roadmap_details[i]
        learning_roadmap.append({
            "week": week,
            "topic": verb.format(topic),
            "details": desc.format(topic)
        })

    # 8. Recruiter Explanation
    suitability_str = "Candidate has a strong profile matching most required stack components." if overall_score >= 80 else \
                      "Candidate displays promising potential but has specific technical gaps to address." if overall_score >= 70 else \
                      "Candidate profile has major skill gaps relative to the job criteria."
    
    recruiter_explanation = {
        "suitability": suitability_str,
        "strengths": [
            f"Demonstrated knowledge in key requirements: {', '.join(matched[:3])}",
            "Coherent project timeline and credentials mentioned in resume",
            "Strong foundation in core developer fundamentals"
        ],
        "weaknesses": [
            f"Missing required technical proficiencies: {', '.join(missing[:3]) if missing else 'None'}",
            "Needs to demonstrate hands-on application of simulated skills"
        ],
        "improvement_areas": [
            f"Address missing skill gaps in {', '.join(missing[:2]) if missing else 'advanced concepts'}",
            "Enhance code deployment portfolio on GitHub"
        ],
        "recommendation_reason": f"With an overall match score of {overall_score}%, the candidate possesses the critical capabilities to succeed, provided they upskill in {missing[0] if missing else 'supplementary toolsets'}."
    }

    # 9. Interview Questions
    interview_questions = {
        "technical": [
            f"Explain the lifecycle and best practices when utilizing {matched[0] if matched else 'Python'}.",
            f"How does {matched[1] if len(matched) > 1 else 'Flask'} compare with alternative tools in the industry?",
            "What database optimization techniques have you applied in your applications?"
        ],
        "programming": [
            "Write a function to check if a list of numbers has any duplicate values.",
            "Write an optimized code snippet to reverse words in a sentence."
        ],
        "projects": [
            "Walk us through one of the key projects listed in your resume. What was your core contribution?",
            "Explain the technical challenges you faced in your projects and how you resolved them."
        ],
        "hr": [
            f"Why are you interested in this role for {job_title or 'Software Engineer'}?",
            "Describe a situation where you had to learn a completely new framework on a tight deadline."
        ],
        "problem_solving": [
            "How would you address a sudden surge of traffic causing slow API response times?",
            "If a feature you deployed breaks a production database, what are your immediate recovery steps?"
        ]
    }

    # 10. Career Summary
    career_summary = f"The candidate has demonstrated a matching score of {overall_score}% for the {job_title} role. They possess valuable skills in {', '.join(matched[:3])}, which matches key criteria. However, their resume currently lacks references to {', '.join(missing[:3]) if missing else 'some required skills'}. Following the recommended 4-week roadmap to learn these skills will elevate their technical competence and interview readiness significantly. Overall, they show strong learning adaptability and are recommended for further screening."

    return {
        "resume_match_score": {
            "overall": overall_score,
            "technical_skills": tech_skills_score,
            "projects": projects_score,
            "education": education_score,
            "experience": experience_score
        },
        "skill_gap": {
            "matched_skills": matched,
            "missing_skills": missing,
            "recommended_skills": recommended_skills
        },
        "company_compatibility": company_compatibility,
        "interview_readiness": {
            "programming": programming,
            "project": project_readiness,
            "communication": communication,
            "problem_solving": problem_solving,
            "overall": overall_readiness
        },
        "learning_roadmap": learning_roadmap,
        "recruiter_explanation": recruiter_explanation,
        "interview_questions": interview_questions,
        "career_summary": career_summary
    }

def recalculate_simulated_report(report_data, simulated_skills, required_skills_str, companies_list):
    """
    Simulates learning new skills. Recalculates match score, company compatibility,
    and interview readiness based on adding simulated skills to matched_skills list.
    """
    sim_skills = [s.strip() for s in simulated_skills if s.strip()]
    if not sim_skills:
        return report_data
        
    orig_matched = report_data["skill_gap"]["matched_skills"]
    orig_missing = report_data["skill_gap"]["missing_skills"]
    
    # 1. New Matched and Missing
    new_matched = list(set(orig_matched + sim_skills))
    new_missing = [m for m in orig_missing if m not in sim_skills]
    
    # 2. Re-score incrementally based on potential skills acquired
    potential_skills_to_acquire = list(set(orig_missing + report_data["skill_gap"].get("recommended_skills", [])))
    acquired_skills = [s for s in potential_skills_to_acquire if s in sim_skills]
    
    if potential_skills_to_acquire:
        acquired_fraction = len(acquired_skills) / len(potential_skills_to_acquire)
    else:
        acquired_fraction = 1.0 if sim_skills else 0.0
        
    orig_tech = report_data["resume_match_score"].get("technical_skills", 70)
    orig_projects = report_data["resume_match_score"].get("projects", 70)
    orig_overall = report_data["resume_match_score"].get("overall", 70)
    
    # Technical score scales from orig_tech to a max of 98
    tech_skills_score = int(orig_tech + (98 - orig_tech) * acquired_fraction)
    tech_skills_score = min(98, max(orig_tech, tech_skills_score))
    
    # Projects score scales from orig_projects to a max of 98
    projects_score = int(orig_projects + (98 - orig_projects) * acquired_fraction)
    projects_score = min(98, max(orig_projects, projects_score))
    
    education_score = report_data["resume_match_score"]["education"]
    experience_score = report_data["resume_match_score"]["experience"]
    
    overall_score = int(0.4 * tech_skills_score + 0.2 * projects_score + 0.1 * education_score + 0.3 * experience_score)
    overall_score = min(98, max(orig_overall, overall_score))
    
    # 3. Re-calculate Company Compatibility
    company_compatibility = []
    base_compatibility = {
        "Google": max(50, overall_score - 7),
        "Amazon": max(50, overall_score - 4),
        "Microsoft": max(50, overall_score - 3),
        "Zoho": min(98, overall_score + 6),
        "Freshworks": min(98, overall_score + 4),
        "Intuit": min(98, overall_score + 2),
        "PhonePe": min(98, overall_score + 1),
        "Uber": max(50, overall_score - 5),
        "Meta": max(50, overall_score - 6),
        "Apple": max(50, overall_score - 8)
    }
    
    for c in companies_list:
        if c in base_compatibility:
            score = base_compatibility[c]
        else:
            offset = sum(ord(char) for char in c) % 15 - 7
            score = min(98, max(50, overall_score + offset))
        company_compatibility.append({
            "company_name": c,
            "compatibility_score": score
        })
    company_compatibility.sort(key=lambda x: x["compatibility_score"], reverse=True)
    
    # 4. Re-calculate Interview Readiness
    programming = min(98, max(50, tech_skills_score - 4))
    project_readiness = projects_score
    communication = report_data["interview_readiness"]["communication"]
    problem_solving = min(98, max(50, tech_skills_score - 6))
    overall_readiness = int((programming + project_readiness + communication + problem_solving) / 4)
    
    return {
        "resume_match_score": {
            "overall": overall_score,
            "technical_skills": tech_skills_score,
            "projects": projects_score,
            "education": education_score,
            "experience": experience_score
        },
        "skill_gap": {
            "matched_skills": new_matched,
            "missing_skills": new_missing,
            "recommended_skills": [r for r in report_data["skill_gap"]["recommended_skills"] if r not in new_matched]
        },
        "company_compatibility": company_compatibility,
        "interview_readiness": {
            "programming": programming,
            "project": project_readiness,
            "communication": communication,
            "problem_solving": problem_solving,
            "overall": overall_readiness
        }
    }

def generate_pdf_report(report_data, job_title, company_name, candidate_name, output_path):
    """
    Generates a beautiful professional PDF report using FPDF library
    and saves it to disk.
    """
    pdf = FPDF()
    pdf.set_auto_page_break(auto=True, margin=15)
    pdf.add_page()
    
    # Title Section
    pdf.set_fill_color(20, 184, 166)  # Accent color Neon Mint #14b8a6
    pdf.rect(0, 0, 210, 40, 'F')
    
    pdf.set_y(10)
    pdf.set_font("Arial", "B", 18)
    pdf.set_text_color(255, 255, 255)
    pdf.cell(0, 10, safe_str("CAREER INTELLIGENCE REPORT"), ln=True, align="C")
    pdf.set_font("Arial", "", 12)
    pdf.cell(0, 8, safe_str("Powered by SemantiHire AI"), ln=True, align="C")
    
    pdf.set_y(50)
    pdf.set_text_color(0, 0, 0)
    pdf.set_font("Arial", "B", 12)
    pdf.cell(100, 8, safe_str(f"Candidate Name: {candidate_name}"), ln=False)
    pdf.cell(0, 8, safe_str(f"Target Job: {job_title}"), ln=True)
    pdf.cell(100, 8, safe_str(f"Company: {company_name}"), ln=False)
    pdf.cell(0, 8, safe_str(f"Overall Match Score: {report_data['resume_match_score']['overall']}%"), ln=True)
    pdf.ln(5)
    
    # Divider
    pdf.set_draw_color(20, 184, 166)
    pdf.line(10, pdf.get_y(), 200, pdf.get_y())
    pdf.ln(5)
    
    # 1. Resume Score Breakdown
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("1. Resume Score Breakdown"), ln=True)
    pdf.set_text_color(0, 0, 0)
    pdf.set_font("Arial", "", 11)
    
    scores = report_data["resume_match_score"]
    pdf.cell(95, 8, safe_str(f"Overall Match: {scores['overall']}%"), border=1, ln=False)
    pdf.cell(95, 8, safe_str(f"Technical Skills: {scores['technical_skills']}%"), border=1, ln=True)
    pdf.cell(95, 8, safe_str(f"Projects Score: {scores['projects']}%"), border=1, ln=False)
    pdf.cell(95, 8, safe_str(f"Education Score: {scores['education']}%"), border=1, ln=True)
    pdf.cell(95, 8, safe_str(f"Experience Score: {scores['experience']}%"), border=1, ln=True)
    pdf.ln(5)
    
    # 2. Skill Gap Analysis
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("2. Skill Gap Analysis"), ln=True)
    pdf.set_text_color(0, 0, 0)
    
    gap = report_data["skill_gap"]
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Matched Skills:"), ln=True)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(", ".join(gap["matched_skills"])))
    pdf.ln(2)
    
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Missing Skills:"), ln=True)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(", ".join(gap["missing_skills"]) if gap["missing_skills"] else "None"))
    pdf.ln(2)
    
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Recommended Skills to Learn:"), ln=True)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(", ".join(gap["recommended_skills"])))
    pdf.ln(5)
    
    # 3. Interview Readiness
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("3. Interview Readiness Indicators"), ln=True)
    pdf.set_text_color(0, 0, 0)
    pdf.set_font("Arial", "", 11)
    
    readiness = report_data["interview_readiness"]
    pdf.cell(95, 8, safe_str(f"Programming Readiness: {readiness['programming']}%"), border=1, ln=False)
    pdf.cell(95, 8, safe_str(f"Project Readiness: {readiness['project']}%"), border=1, ln=True)
    pdf.cell(95, 8, safe_str(f"Communication Readiness: {readiness['communication']}%"), border=1, ln=False)
    pdf.cell(95, 8, safe_str(f"Problem Solving Readiness: {readiness['problem_solving']}%"), border=1, ln=True)
    pdf.cell(95, 8, safe_str(f"Overall Interview Readiness: {readiness['overall']}%"), border=1, ln=True)
    pdf.ln(5)
    
    # 4. Learning Roadmap
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("4. Personalized Learning Roadmap"), ln=True)
    pdf.set_text_color(0, 0, 0)
    
    for item in report_data["learning_roadmap"]:
        pdf.set_font("Arial", "B", 11)
        pdf.cell(0, 6, safe_str(f"{item['week']}: {item['topic']}"), ln=True)
        pdf.set_font("Arial", "", 11)
        pdf.multi_cell(0, 6, safe_str(item['details']))
        pdf.ln(2)
    pdf.ln(3)
    
    # Page Break for details
    pdf.add_page()
    
    # 5. Recruiter Explanation
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("5. Recruiter Assessment & Explanations"), ln=True)
    pdf.set_text_color(0, 0, 0)
    
    rec = report_data["recruiter_explanation"]
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Candidate Suitability:"), ln=True)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(rec["suitability"]))
    pdf.ln(2)
    
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Key Strengths:"), ln=True)
    pdf.set_font("Arial", "", 11)
    for s in rec["strengths"]:
        pdf.cell(0, 6, safe_str(f"- {s}"), ln=True)
    pdf.ln(2)
    
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Weaknesses & Areas Requiring Improvement:"), ln=True)
    pdf.set_font("Arial", "", 11)
    for w in rec["weaknesses"] + rec["improvement_areas"]:
        pdf.cell(0, 6, safe_str(f"- {w}"), ln=True)
    pdf.ln(2)
    
    pdf.set_font("Arial", "B", 11)
    pdf.cell(0, 6, safe_str("Recommendation Rationale:"), ln=True)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(rec["recommendation_reason"]))
    pdf.ln(5)
    
    # 6. Career Summary
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("6. Career Summary"), ln=True)
    pdf.set_text_color(0, 0, 0)
    pdf.set_font("Arial", "", 11)
    pdf.multi_cell(0, 6, safe_str(report_data["career_summary"]))
    pdf.ln(5)
    
    # 7. AI Interview Questions
    pdf.set_font("Arial", "B", 14)
    pdf.set_text_color(20, 184, 166)
    pdf.cell(0, 10, safe_str("7. AI Generated Practice Questions"), ln=True)
    pdf.set_text_color(0, 0, 0)
    
    questions = report_data["interview_questions"]
    for qtype, qlist in questions.items():
        pdf.set_font("Arial", "B", 11)
        pdf.cell(0, 6, safe_str(f"{qtype.capitalize()} Questions:"), ln=True)
        pdf.set_font("Arial", "", 11)
        for q in qlist:
            pdf.multi_cell(0, 6, safe_str(f"- {q}"))
        pdf.ln(2)
        
    pdf.output(output_path)
