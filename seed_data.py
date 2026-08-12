import os
import sqlite3
import json
from werkzeug.security import generate_password_hash
from fpdf import FPDF
from database import get_db_connection, init_db
from ai_screening import score_resume, extract_text_from_pdf

def create_pdf(filename, text_lines):
    pdf = FPDF()
    pdf.add_page()
    pdf.set_font("Arial", size=12)
    for line in text_lines:
        pdf.cell(200, 10, txt=line, ln=True)
    pdf.output(filename)

def seed():
    init_db()
    conn = get_db_connection()
    cursor = conn.cursor()

    cursor.execute('DELETE FROM career_intelligence')
    cursor.execute('DELETE FROM applications')
    cursor.execute('DELETE FROM jobs')
    cursor.execute('DELETE FROM users')

    print("Creating sample users...")
    cursor.execute('INSERT INTO users (username, password, role, company_name, name) VALUES (?, ?, ?, ?, ?)',
                   ('client1', generate_password_hash('password'), 'client', 'TechCorp', ''))
    client_id = cursor.lastrowid

    cursor.execute('INSERT INTO users (username, password, role, company_name, name) VALUES (?, ?, ?, ?, ?)',
                   ('admin1', generate_password_hash('madurai'), 'admin', '', 'System Admin'))
    
    # 2 Freelancers for testing 75% threshold
    freelancers = [
        ('alice', 'Alice Sharma'),
        ('bob', 'Bob Kumar')
    ]
    freelancer_ids = []
    for username, name in freelancers:
        cursor.execute('INSERT INTO users (username, password, role, company_name, name) VALUES (?, ?, ?, ?, ?)',
                       (username, generate_password_hash('password'), 'freelancer', '', name))
        freelancer_ids.append(cursor.lastrowid)

    print("Creating 10 top company jobs...")
    companies = [
        {
            'company': 'Google',
            'title': 'Software Engineer',
            'desc': '<ul class="req-list"><li>Strong Data Structures and Algorithms.</li><li>Proficiency in Python, Java, C++, or Go.</li><li>Full-stack development knowledge.</li><li>System design and scalable architecture.</li><li>Git, REST APIs, and cloud basics.</li></ul>',
            'req': 'Python, Java, C++, Go, REST APIs, System Design, Algorithms'
        },
        {
            'company': 'Amazon',
            'title': 'SDE II',
            'desc': '<ul class="req-list"><li>Strong coding in Java, Python, or C++.</li><li>Data Structures and Algorithms.</li><li>SQL and database fundamentals.</li><li>AWS or cloud exposure.</li><li>Problem-solving and system design basics.</li></ul>',
            'req': 'Java, Python, C++, SQL, AWS, Algorithms, System Design'
        },
        {
            'company': 'Microsoft',
            'title': 'Software Engineer',
            'desc': '<ul class="req-list"><li>C#, Java, Python, or C++.</li><li>OOP and design patterns.</li><li>Web development basics.</li><li>Azure/cloud knowledge.</li><li>Debugging and teamwork skills.</li></ul>',
            'req': 'C#, Java, Python, C++, Azure, OOP, Design Patterns'
        },
        {
            'company': 'Meta',
            'title': 'Enterprise Engineer',
            'desc': '<ul class="req-list"><li>JavaScript, React, Python, or PHP.</li><li>DSA and algorithmic thinking.</li><li>Frontend and backend development.</li><li>API integration.</li><li>Strong product-building mindset.</li></ul>',
            'req': 'JavaScript, React, Python, PHP, DSA, API'
        },
        {
            'company': 'Apple',
            'title': 'iOS/Software Engineer',
            'desc': '<ul class="req-list"><li>Swift, Objective-C, C++, or Python.</li><li>iOS or software engineering basics.</li><li>OOP and system design.</li><li>Testing and debugging.</li><li>Strong coding standards.</li></ul>',
            'req': 'Swift, Objective-C, C++, Python, iOS, OOP'
        },
        {
            'company': 'Intuit',
            'title': 'Backend Developer',
            'desc': '<ul class="req-list"><li>Python, Java, JavaScript, or C++.</li><li>Agile development.</li><li>REST APIs and backend logic.</li><li>SQL and database knowledge.</li><li>Strong collaboration and problem-solving.</li></ul>',
            'req': 'Python, Java, JavaScript, C++, REST APIs, SQL'
        },
        {
            'company': 'Freshworks',
            'title': 'Platform Engineer',
            'desc': '<ul class="req-list"><li>DSA and OOP.</li><li>REST APIs and microservices.</li><li>Backend development.</li><li>SQL/RDBMS knowledge.</li><li>Cloud/DevOps exposure.</li></ul>',
            'req': 'DSA, OOP, REST APIs, Microservices, SQL, DevOps'
        },
        {
            'company': 'Zoho',
            'title': 'Member Technical Staff',
            'desc': '<ul class="req-list"><li>C, C++, Java, or Python.</li><li>DSA and OOP.</li><li>Strong logical thinking.</li><li>Web or software development basics.</li><li>Willingness to learn new tools quickly.</li></ul>',
            'req': 'C, C++, Java, Python, DSA, OOP'
        },
        {
            'company': 'PhonePe',
            'title': 'Mobile/Backend Engineer',
            'desc': '<ul class="req-list"><li>Java, Kotlin, Python, or JavaScript.</li><li>Backend or mobile development.</li><li>SQL and API knowledge.</li><li>Debugging and optimization.</li><li>Strong analytical skills.</li></ul>',
            'req': 'Java, Kotlin, Python, JavaScript, SQL, API'
        },
        {
            'company': 'Uber',
            'title': 'Backend Software Engineer',
            'desc': '<ul class="req-list"><li>Python, Java, Go, or C++.</li><li>DSA and system design.</li><li>Microservices and distributed systems.</li><li>SQL and caching basics.</li><li>Ability to work in fast-paced teams.</li></ul>',
            'req': 'Python, Java, Go, C++, DSA, Microservices, SQL'
        }
    ]

    for c in companies:
        cursor.execute('''
            INSERT INTO jobs (client_id, company_name, title, description, required_skills, experience, budget)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        ''', (client_id, c['company'], c['title'], c['desc'], c['req'], '1-3 years', 'Competitive'))
    
    # Store the last inserted job id for the mock applications below
    job_id = cursor.lastrowid

    print("Sample jobs created.")

    print("Generating mock resumes and applications...")
    os.makedirs('uploads', exist_ok=True)
    
    mock_resumes = [
        {
            'freelancer_id': freelancer_ids[0],
            'name': 'Alice Sharma',
            'email': 'alice@example.com',
            'lines': [
                "Alice Sharma - Developer",
                "Skills: Python, Flask, SQLite, HTML",
                "Built several web apps."
            ]
        },
        {
            'freelancer_id': freelancer_ids[1],
            'name': 'Bob Kumar',
            'email': 'bob@example.com',
            'lines': [
                "Bob Kumar - Junior Dev",
                "Skills: Python, HTML, CSS, JavaScript",
                "Looking for a job."
            ]
        }
    ]

    # Pre-calculated high-quality JSON reports
    alice_report = {
      "resume_match_score": {
        "overall": 75,
        "technical_skills": 70,
        "projects": 80,
        "education": 85,
        "experience": 60
      },
      "skill_gap": {
        "matched_skills": ["Python", "HTML"],
        "missing_skills": ["Java", "C++", "Go", "REST APIs", "System Design", "Algorithms"],
        "recommended_skills": ["Docker", "AWS", "Node.js", "Redis"]
      },
      "company_compatibility": [
        {"company_name": "Zoho", "compatibility_score": 81},
        {"company_name": "Freshworks", "compatibility_score": 79},
        {"company_name": "Intuit", "compatibility_score": 77},
        {"company_name": "PhonePe", "compatibility_score": 76},
        {"company_name": "Microsoft", "compatibility_score": 72},
        {"company_name": "Amazon", "compatibility_score": 71},
        {"company_name": "Uber", "compatibility_score": 70},
        {"company_name": "Meta", "compatibility_score": 69},
        {"company_name": "Google", "compatibility_score": 68},
        {"company_name": "Apple", "compatibility_score": 67}
      ],
      "interview_readiness": {
        "programming": 70,
        "project": 80,
        "communication": 75,
        "problem_solving": 70,
        "overall": 74
      },
      "learning_roadmap": [
        {"week": "Week 1", "topic": "Learn Java Fundamentals", "details": "Understand syntax, OOP principles, and compilation flow in Java."},
        {"week": "Week 2", "topic": "Study Data Structures & Algorithms", "details": "Focus on array, tree traversal, search, and sorting patterns."},
        {"week": "Week 3", "topic": "REST APIs & System Design", "details": "Build REST architectures and read caching systems (Redis)."},
        {"week": "Week 4", "topic": "Deploy and Practice Mock Sessions", "details": "Deploy to cloud (AWS/Docker) and practice core interview answers."}
      ],
      "recruiter_explanation": {
        "suitability": "Alice शर्मा displays strong potential with Python/Flask web development skills but needs to acquire Java/Go backend proficiencies.",
        "strengths": [
          "Demonstrated knowledge in key requirements: Python, Flask",
          "Solid portfolio showing hands-on web application development",
          "Clear educational credentials and state management understanding"
        ],
        "weaknesses": [
          "No references to Java, C++, or Go in resume profile",
          "Needs further exposure to microservices architecture design"
        ],
        "improvement_areas": [
          "Gain hands-on skills with Java and Go standard libraries",
          "Acquire cloud certifications or Docker containerization skills"
        ],
        "recommendation_reason": "With an overall match score of 75%, Alice Sharma possesses the critical capabilities to succeed, provided she upskills in Java."
      },
      "interview_questions": {
        "technical": [
          "Explain the lifecycle and best practices when utilizing Flask routing namespaces.",
          "How does SQLite compare with PostgreSQL in multi-threaded production models?",
          "What database optimization techniques have you applied in your projects?"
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
          "Why are you interested in this Software Engineer role?",
          "Describe a situation where you had to learn a completely new framework on a tight deadline."
        ],
        "problem_solving": [
          "How would you address a sudden surge of traffic causing slow API response times?",
          "If a feature you deployed breaks a production database, what are your immediate recovery steps?"
        ]
      },
      "career_summary": "The candidate has demonstrated a matching score of 75% for the Software Engineer role. She possesses valuable skills in Python/Flask. However, her resume currently lacks references to Java, C++, Go. Following the recommended 4-week roadmap will elevate her technical competence. Overall, she shows strong learning adaptability and is recommended for further rounds."
    }

    bob_report = {
      "resume_match_score": {
        "overall": 50,
        "technical_skills": 40,
        "projects": 50,
        "education": 60,
        "experience": 50
      },
      "skill_gap": {
        "matched_skills": ["Python"],
        "missing_skills": ["Java", "C++", "Go", "REST APIs", "System Design", "Algorithms", "Flask"],
        "recommended_skills": ["Docker", "AWS", "Node.js", "Git"]
      },
      "company_compatibility": [
        {"company_name": "Zoho", "compatibility_score": 55},
        {"company_name": "Freshworks", "compatibility_score": 53},
        {"company_name": "Intuit", "compatibility_score": 52},
        {"company_name": "PhonePe", "compatibility_score": 51},
        {"company_name": "Microsoft", "compatibility_score": 48},
        {"company_name": "Amazon", "compatibility_score": 46},
        {"company_name": "Uber", "compatibility_score": 45},
        {"company_name": "Meta", "compatibility_score": 42},
        {"company_name": "Google", "compatibility_score": 40},
        {"company_name": "Apple", "compatibility_score": 38}
      ],
      "interview_readiness": {
        "programming": 45,
        "project": 50,
        "communication": 60,
        "problem_solving": 40,
        "overall": 49
      },
      "learning_roadmap": [
        {"week": "Week 1", "topic": "Basic Web Frameworks", "details": "Study Flask or Django to start building server endpoints in Python."},
        {"week": "Week 2", "topic": "OOP and Language Extensions", "details": "Explore Java or C++ variables, class models, and data types."},
        {"week": "Week 3", "topic": "Databases and SQL APIs", "details": "Practice schema design, queries, and linking code to databases."},
        {"week": "Week 4", "topic": "Project Deployment Basics", "details": "Learn Git controls and upload basic applications to GitHub."}
      ],
      "recruiter_explanation": {
        "suitability": "Bob Kumar currently falls short of software engineer entry requirements and needs core backend training.",
        "strengths": [
          "Basic python knowledge mentioned",
          "Willingness to learn frameworks"
        ],
        "weaknesses": [
          "Significant skill gaps across Java, Go, C++, and databases",
          "Lack of complex project examples in portfolio"
        ],
        "improvement_areas": [
          "Learn Flask or Django framework",
          "Study data structures and database systems"
        ],
        "recommendation_reason": "With a matching score of 50%, Bob is currently rejected but can be reassessed after completing backend upskilling."
      },
      "interview_questions": {
        "technical": [
          "What is the difference between compiler and interpreter languages?",
          "How do you organize directories in a standard Python project?"
        ],
        "programming": [
          "Write a program to print numbers from 1 to 50."
        ],
        "projects": [
          "Explain the purpose of your most recent application."
        ],
        "hr": [
          "Tell us about your technical hobbies.",
          "How do you handle tasks under pressure?"
        ],
        "problem_solving": [
          "How would you troubleshoot a program that is crashing on startup?"
        ]
      },
      "career_summary": "Bob Kumar matches 50% of criteria. Upskilling across key backend structures and completing modular projects is highly recommended."
    }

    for mock in mock_resumes:
        filename = f"{mock['freelancer_id']}_{job_id}_mock_resume.pdf"
        filepath = os.path.join('uploads', filename)
        create_pdf(filepath, mock['lines'])
        
        # Fetch the required skills for this job_id
        resume_text = extract_text_from_pdf(filepath)
        cursor.execute('SELECT required_skills FROM jobs WHERE id = ?', (job_id,))
        job_req_skills = cursor.fetchone()['required_skills']
        ai_result = score_resume(resume_text, job_req_skills)
        
        cursor.execute('''
            INSERT INTO applications (job_id, freelancer_id, name, email, resume_filename, resume_text, status, matched_skills)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        ''', (job_id, mock['freelancer_id'], mock['name'], mock['email'], filename, resume_text, ai_result['status'], ai_result['matched_skills']))
        
        app_id = cursor.lastrowid
        
        # Seed career intelligence reports directly
        report_data = alice_report if mock['freelancer_id'] == freelancer_ids[0] else bob_report
        cursor.execute('''
            INSERT INTO career_intelligence (application_id, report_json)
            VALUES (?, ?)
        ''', (app_id, json.dumps(report_data)))

    conn.commit()
    conn.close()
    print("TechCorp MVP seed data generated successfully!")

if __name__ == '__main__':
    seed()
