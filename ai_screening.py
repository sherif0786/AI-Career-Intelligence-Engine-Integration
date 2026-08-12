import re
import os
import PyPDF2
from google import genai
from google.genai import errors

def extract_text_from_pdf(pdf_path):
    """
    Extracts and returns the text content of a PDF file.
    Returns an empty string if extraction fails.
    """
    text = ""
    try:
        with open(pdf_path, 'rb') as file:
            reader = PyPDF2.PdfReader(file)
            for page in reader.pages:
                page_text = page.extract_text()
                if page_text:
                    text += page_text + " "
    except Exception as e:
        print(f"Error extracting PDF: {e}")
    return text.strip()

def _keyword_score_resume(resume_text, required_skills_str):
    """
    Legacy Keyword Matching Fallback:
    - Counts how many required keywords are present.
    - match_percentage = (matched_skills / total_required_skills) * 100
    - If score >= 75%, mark candidate shortlisted.
    """
    resume_lower = resume_text.lower()
    
    # Parse required skills
    required_skills = [s.strip().lower() for s in required_skills_str.split(',') if s.strip()]
    total_skills = len(required_skills)
    
    matched_skills = []
    
    if total_skills == 0:
        return {'status': 'Shortlisted', 'matched_skills': 'None required'}

    # Count matching skills
    for skill in required_skills:
        if skill in resume_lower:
            matched_skills.append(skill)
            
    match_percentage = (len(matched_skills) / total_skills) * 100
    
    if match_percentage >= 75:
        status = "Shortlisted"
    else:
        status = "Application Rejected"

    matched_skills_str = ", ".join(matched_skills) if matched_skills else "No matching skills found"
    return {
        'status': status,
        'matched_skills': f"{matched_skills_str} (Keyword Fallback)"
    }

def score_resume(resume_text, required_skills_str, job_title=None, job_desc=None, job_experience=None):
    """
    Performs AI-powered semantic resume screening using the official Google GenAI SDK.
    Falls back to legacy keyword matching if GEMINI_API_KEY is not configured or the API fails.
    """
    # 1. Error Handling: Invalid / Empty Resume
    if not resume_text or not resume_text.strip():
        print("[AI Screening] Error: Resume text is empty or could not be parsed.")
        return {
            'status': 'Application Rejected',
            'matched_skills': 'The resume file is empty or could not be read.'
        }

    # 2. Check for Gemini API key configuration
    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        print("[AI Screening] Warning: GEMINI_API_KEY environment variable is not set. Falling back to keyword matching.")
        return _keyword_score_resume(resume_text, required_skills_str)

    # 3. Call Gemini API for semantic evaluation
    try:
        # Initialize Google GenAI client (it automatically loads GEMINI_API_KEY from environment)
        client = genai.Client()
        
        prompt = f"""
You are an expert recruitment system. Analyze the candidate's resume against the job criteria using semantic understanding.
Understand the meaning of skills, experience, and projects rather than checking exact keywords (e.g., if the job requires Python, a resume mentioning Django or FastAPI is relevant. If the job requires frontend, React/Vue is relevant).

JOB DETAILS:
- Title: {job_title or "Not specified"}
- Required Skills: {required_skills_str or "Not specified"}
- Experience Required: {job_experience or "Not specified"}
- Description: {job_desc or "Not specified"}

CANDIDATE RESUME CONTENT:
{resume_text}

Determine if the candidate should be Shortlisted or Rejected.
You must return your output exactly in the following format (including the prefixes 'Decision:' and 'Reason:'):

Decision: <Shortlisted or Rejected>
Reason: <One professional sentence explaining the alignment or gap>

Remember: Output ONLY the Decision and Reason lines. Do not add formatting like markdown code blocks, intro, or outro text.
"""
        
        # Call the currently supported Gemini 2.0 Flash model
        response = client.models.generate_content(
            model='gemini-2.0-flash',
            contents=prompt,
        )
        
        response_text = response.text or ""
        print(f"[AI Screening] Gemini Response:\n{response_text}")

        # Parse Decision and Reason from Gemini response
        decision_match = re.search(r"Decision:\s*(Shortlisted|Rejected)", response_text, re.IGNORECASE)
        reason_match = re.search(r"Reason:\s*(.+)", response_text, re.IGNORECASE)
        
        if decision_match:
            decision_val = decision_match.group(1).strip().lower()
            status = "Shortlisted" if decision_val == "shortlisted" else "Application Rejected"
        else:
            # Fallback regex search for keywords in text
            if "shortlisted" in response_text.lower():
                status = "Shortlisted"
            else:
                status = "Application Rejected"

        if reason_match:
            reason_val = reason_match.group(1).strip()
        else:
            # Fallback if reason format is not matched but we have some text
            reason_val = response_text.strip().replace('\n', ' ')[:250] or "Candidate profile reviewed by AI."

        return {
            'status': status,
            'matched_skills': reason_val
        }

    except errors.APIError as e:
        print(f"[AI Screening] Gemini API Error: {e}. Falling back to keyword matching.")
        return _keyword_score_resume(resume_text, required_skills_str)
    except Exception as e:
        print(f"[AI Screening] Unexpected error calling Gemini API: {e}. Falling back to keyword matching.")
        return _keyword_score_resume(resume_text, required_skills_str)
