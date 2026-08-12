import os
from flask import Flask, render_template, request, redirect, url_for, session, flash, make_response, send_from_directory
from datetime import timedelta
from werkzeug.utils import secure_filename
from werkzeug.security import generate_password_hash, check_password_hash
from dotenv import load_dotenv
from database import get_db_connection, init_db
from ai_screening import extract_text_from_pdf, score_resume
import json
from career_intelligence import generate_career_report, recalculate_simulated_report, generate_pdf_report

load_dotenv()

app = Flask(__name__)
app.secret_key = 'techcorp_mvp_secret_key'
app.config['PERMANENT_SESSION_LIFETIME'] = timedelta(days=30)
app.config['UPLOAD_FOLDER'] = 'uploads'
ALLOWED_EXTENSIONS = {'pdf'}

os.makedirs(app.config['UPLOAD_FOLDER'], exist_ok=True)

def allowed_file(filename):
    return '.' in filename and filename.rsplit('.', 1)[1].lower() in ALLOWED_EXTENSIONS

with app.app_context():
    init_db()

@app.after_request
def add_header(response):
    # Prevent browser caching of pages to ensure 'Back' button requires re-validation
    response.headers['Cache-Control'] = 'no-cache, no-store, must-revalidate, public, max-age=0'
    response.headers['Pragma'] = 'no-cache'
    response.headers['Expires'] = '0'
    return response

@app.context_processor
def inject_companies():
    conn = get_db_connection()
    companies = conn.execute('SELECT DISTINCT company_name FROM jobs WHERE company_name IS NOT NULL AND company_name != "" ORDER BY company_name').fetchall()
    conn.close()
    return dict(global_companies=[c['company_name'] for c in companies])

@app.route('/')
def index():
    return render_template('index.html')

@app.route('/about')
def about():
    return render_template('about.html')

@app.route('/contact')
def contact():
    return render_template('contact.html')

@app.route('/register', methods=['GET', 'POST'])
def register():
    if request.method == 'GET':
        if 'next' in request.args:
            session['next_url'] = request.args.get('next')
            
    if request.method == 'POST':
        username = request.form['username']
        password = generate_password_hash(request.form['password'])
        role = request.form['role']
        company_name = request.form.get('company_name', '')
        name = request.form.get('name', '')

        conn = get_db_connection()
        try:
            conn.execute('INSERT INTO users (username, password, role, company_name, name) VALUES (?, ?, ?, ?, ?)',
                         (username, password, role, company_name, name))
            user_id = conn.execute('SELECT last_insert_rowid()').fetchone()[0]
            
            # Security Audit Log
            conn.execute('INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)',
                         (user_id, 'USER_REGISTERED', f'Role: {role}, IP: {request.remote_addr}'))
            
            conn.commit()
            
            # Auto-login and redirect if registration was initiated via an Apply button
            next_url = session.pop('next_url', None)
            if next_url and role == 'freelancer':
                session.permanent = True
                session['user_id'] = user_id
                session['role'] = role
                session['name'] = name or company_name
                
                # Create another security audit log for auto-login
                conn.execute('INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)',
                             (user_id, 'USER_LOGIN', f'Auto-login after registration redirect. IP: {request.remote_addr}'))
                conn.commit()
                
                flash('Registration successful! You have been logged in automatically.', 'success')
                return redirect(next_url)
                
            flash('Registration successful! Please login.', 'success')
            return redirect(url_for('login'))
        except Exception as e:
            flash('Username already exists.', 'danger')
        finally:
            conn.close()
    return render_template('register.html')

@app.route('/login', methods=['GET', 'POST'])
def login():
    if request.method == 'POST':
        username = request.form['username']
        password = request.form['password']

        conn = get_db_connection()
        user = conn.execute('SELECT * FROM users WHERE username = ?', (username,)).fetchone()
        conn.close()

        if user and check_password_hash(user['password'], password):
            session.permanent = True
            session['user_id'] = user['id']
            session['role'] = user['role']
            session['name'] = user['name'] or user['company_name']
            
            # Security Audit Log
            conn = get_db_connection()
            conn.execute('INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)',
                         (user['id'], 'USER_LOGIN', f'Successful authentication. IP: {request.remote_addr}'))
            conn.commit()
            conn.close()
            
            if user['role'] == 'client':
                return redirect(url_for('client_dashboard'))
            elif user['role'] == 'freelancer':
                return redirect(url_for('freelancer_dashboard'))
            elif user['role'] == 'admin':
                return redirect(url_for('admin_dashboard'))
        else:
            flash('Invalid credentials', 'danger')

    return render_template('login.html')

@app.route('/logout')
def logout():
    session.clear()
    return redirect(url_for('index'))

@app.route('/profile')
def profile():
    if not session.get('user_id'): return redirect(url_for('login'))
    conn = get_db_connection()
    user = conn.execute('SELECT * FROM users WHERE id = ?', (session['user_id'],)).fetchone()
    conn.close()
    
    # Calculate profile completion percentage
    profile_fields = ['name', 'headline', 'bio', 'phone', 'location', 'skills', 
                     'education', 'experience', 'projects', 'certifications', 
                     'achievements', 'languages', 'social_links', 'career_preferences', 'resume_file']
    
    filled_fields = sum(1 for field in profile_fields if user and user[field])
    completion_percentage = int((filled_fields / len(profile_fields)) * 100) if profile_fields else 0
    
    return render_template('profile.html', user=user, completion_percentage=completion_percentage)

@app.route('/update_profile', methods=['POST'])
def update_profile():
    if not session.get('user_id'): return redirect(url_for('login'))
    conn = get_db_connection()
    
    name = request.form.get('name', '')
    company_name = request.form.get('company_name', '')
    headline = request.form.get('headline', '')
    bio = request.form.get('bio', '')
    phone = request.form.get('phone', '')
    location = request.form.get('location', '')
    skills = request.form.get('skills', '')
    education = request.form.get('education', '')
    experience = request.form.get('experience', '')
    projects = request.form.get('projects', '')
    certifications = request.form.get('certifications', '')
    achievements = request.form.get('achievements', '')
    languages = request.form.get('languages', '')
    social_links = request.form.get('social_links', '')
    career_preferences = request.form.get('career_preferences', '')
    
    conn.execute('''
        UPDATE users SET 
        name = ?, company_name = ?, headline = ?, bio = ?, phone = ?, location = ?, 
        skills = ?, education = ?, experience = ?, projects = ?, 
        certifications = ?, achievements = ?, languages = ?, 
        social_links = ?, career_preferences = ?
        WHERE id = ?
    ''', (name, company_name, headline, bio, phone, location, skills, education, experience, 
          projects, certifications, achievements, languages, social_links, 
          career_preferences, session['user_id']))
    
    # Security Audit Log
    conn.execute('INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)',
                 (session['user_id'], 'PROFILE_UPDATED', f'Profile modified by user. IP: {request.remote_addr}'))
                 
    conn.commit()
    if name:
        session['name'] = name
    conn.close()
    flash('Profile updated successfully!', 'success')
    return redirect(url_for('profile'))

@app.route('/upload_resume', methods=['POST'])
def upload_resume():
    if not session.get('user_id'): return redirect(url_for('login'))
    
    if 'resume' not in request.files:
        flash('No resume file part', 'danger')
        return redirect(url_for('profile'))
        
    file = request.files['resume']
    if file.filename == '':
        flash('No selected file', 'danger')
        return redirect(url_for('profile'))
        
    if file and allowed_file(file.filename):
        filename = secure_filename(f"user_{session['user_id']}_{file.filename}")
        
        # Ensure a directory for user resumes exists within static or uploads
        resume_dir = os.path.join(app.config['UPLOAD_FOLDER'], 'resumes')
        os.makedirs(resume_dir, exist_ok=True)
        
        filepath = os.path.join(resume_dir, filename)
        file.save(filepath)
        
        conn = get_db_connection()
        conn.execute('UPDATE users SET resume_file = ? WHERE id = ?', (filename, session['user_id']))
        conn.commit()
        conn.close()
        
        flash('Resume uploaded successfully!', 'success')
    else:
        flash('Invalid file format. Only PDFs allowed.', 'danger')
        
    return redirect(url_for('profile'))

# --- Client Routes ---
@app.route('/client/dashboard')
def client_dashboard():
    if session.get('role') != 'client': return redirect(url_for('login'))
    conn = get_db_connection()
    jobs = conn.execute('SELECT * FROM jobs WHERE client_id = ? ORDER BY created_at DESC', (session['user_id'],)).fetchall()
    conn.close()
    return render_template('client_dashboard.html', jobs=jobs)

@app.route('/client/post_job', methods=['GET', 'POST'])
def post_job():
    if session.get('role') != 'client': return redirect(url_for('login'))
    
    if request.method == 'POST':
        conn = get_db_connection()
        user = conn.execute('SELECT company_name FROM users WHERE id = ?', (session['user_id'],)).fetchone()
        
        conn.execute('''
            INSERT INTO jobs (client_id, company_name, title, description, required_skills, experience, budget)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        ''', (
            session['user_id'], user['company_name'], request.form['title'], request.form['description'], 
            request.form['required_skills'], request.form.get('experience', ''), request.form.get('budget', '')
        ))
        conn.commit()
        conn.close()
        flash('Job posted successfully!', 'success')
        return redirect(url_for('client_dashboard'))
        
    return render_template('post_job.html')

@app.route('/client/job/<int:job_id>')
def job_details(job_id):
    if session.get('role') != 'client': return redirect(url_for('login'))
    conn = get_db_connection()
    job = conn.execute('SELECT * FROM jobs WHERE id = ? AND client_id = ?', (job_id, session['user_id'])).fetchone()
    if not job:
        conn.close()
        return "Job not found", 404
        
    # ONLY show shortlisted candidates to the client
    apps = conn.execute('''
        SELECT id, freelancer_id, name, email, resume_filename, matched_skills, status 
        FROM applications 
        WHERE job_id = ? AND status = 'Shortlisted'
    ''', (job_id,)).fetchall()
    
    conn.close()
    return render_template('job_details.html', job=job, apps=apps)

# --- Freelancer Routes ---
@app.route('/companies')
def companies():
    conn = get_db_connection()
    jobs = conn.execute('SELECT id, company_name, title, description, required_skills, experience FROM jobs WHERE company_name IS NOT NULL AND company_name != "" ORDER BY company_name').fetchall()
    conn.close()
    
    companies_dict = {}
    for job in jobs:
        c_name = job['company_name']
        if c_name not in companies_dict:
            companies_dict[c_name] = []
        companies_dict[c_name].append({
            'id': job['id'],
            'title': job['title'],
            'description': job['description'],
            'required_skills': job['required_skills'],
            'experience': job['experience']
        })
        
    company_info = {
        "Intuit India": "Intuit India hires freshers with good academic performance and strong fundamentals in computer science. Candidates should know programming languages like Java, Python, or C++ along with DSA and core subjects like DBMS, OS, and OOP. Having projects or internship experience is preferred. The interview process includes coding tests and technical rounds focused on problem-solving.",
        "Freshworks": "Freshworks expects freshers with strong logical thinking and programming skills in languages like Java, Python, or JavaScript. Good knowledge of DSA and basic CS subjects is important. Projects and GitHub activity add value. The selection process includes online tests and technical interviews.",
        "Zoho": "Zoho looks for candidates with strong aptitude, reasoning, and coding skills. Knowledge of programming languages like C, C++, Java, or Python and good DSA practice is required. Projects are helpful but not mandatory. The process includes aptitude, coding, and technical rounds.",
        "Google": "Google hires candidates with excellent DSA skills and strong programming knowledge. Candidates should be good in at least one language like C++, Java, or Python and understand core CS subjects well. Projects or open-source contributions are preferred. The process is highly competitive and focused on algorithms.",
        "Amazon": "Amazon expects strong coding skills, DSA knowledge, and problem-solving ability. Candidates should also understand OOP concepts and core CS subjects. Leadership principles play an important role in interviews. The process includes coding and behavioral rounds.",
        "Microsoft": "Microsoft prefers candidates with strong programming and DSA skills along with solid CS fundamentals. Knowledge of Java, C++, or Python is expected. Projects and internships are a plus. Interviews focus on coding and problem-solving.",
        "Meta": "Meta hires candidates with strong algorithmic and problem-solving skills. Good knowledge of DSA and at least one programming language is required. Competitive programming or strong projects are preferred. Interviews are heavily coding-focused.",
        "Apple": "Apple expects strong technical skills, especially in DSA and core CS subjects. Programming knowledge is required, and iOS/Swift is a plus. Good project experience is preferred. Interviews focus on coding and system thinking.",
        "PhonePe": "PhonePe looks for candidates with strong coding skills and DSA knowledge along with backend and database understanding. Projects in backend or full-stack development are preferred. The process includes coding and system-based interviews.",
        "Uber": "Uber expects strong problem-solving skills and good knowledge of DSA and algorithms. Basic system design understanding is preferred. Candidates with projects or internships have an advantage. Interviews focus on coding and scalability concepts."
    }
        
    return render_template('companies.html', companies=companies_dict, company_info=company_info)
@app.route('/freelancer/dashboard')
def freelancer_dashboard():
    if session.get('role') != 'freelancer': return redirect(url_for('login'))
    conn = get_db_connection()
    all_jobs = conn.execute('SELECT * FROM jobs ORDER BY created_at DESC').fetchall()
    
    my_apps = conn.execute('''
        SELECT a.id, a.job_id, a.status, a.created_at, j.title as job_title, j.company_name
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.freelancer_id = ?
    ''', (session['user_id'],)).fetchall()
    
    app_job_ids = [app['job_id'] for app in my_apps]
    conn.close()
    return render_template('freelancer_dashboard.html', jobs=all_jobs, my_apps=my_apps, app_job_ids=app_job_ids)

@app.route('/freelancer/apply/<int:job_id>', methods=['GET', 'POST'])
def apply_job(job_id):
    if session.get('role') != 'freelancer': 
        return redirect(url_for('register', next=url_for('apply_job', job_id=job_id)))
    
    conn = get_db_connection()
    job = conn.execute('SELECT * FROM jobs WHERE id = ?', (job_id,)).fetchone()
    
    if request.method == 'POST':
        name = request.form['name']
        email = request.form['email']
        
        if 'resume' not in request.files:
            flash('No file part', 'danger')
            return redirect(request.url)
        file = request.files['resume']
        if file.filename == '':
            flash('No selected file', 'danger')
            return redirect(request.url)
            
        if file and allowed_file(file.filename):
            filename = secure_filename(f"{session['user_id']}_{job_id}_{file.filename}")
            filepath = os.path.join(app.config['UPLOAD_FOLDER'], filename)
            file.save(filepath)
            
            # --- AI Screening (Gemini Semantic / Keyword Fallback) ---
            resume_text = extract_text_from_pdf(filepath)
            ai_result = score_resume(
                resume_text=resume_text,
                required_skills_str=job['required_skills'],
                job_title=job['title'],
                job_desc=job['description'],
                job_experience=job['experience']
            )
            
            # Save Application
            cursor = conn.cursor()
            cursor.execute('''
                INSERT INTO applications (job_id, freelancer_id, name, email, resume_filename, resume_text, status, matched_skills)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ''', (job_id, session['user_id'], name, email, filename, resume_text, ai_result['status'], ai_result['matched_skills']))
            application_id = cursor.lastrowid
            
            # Security Audit Log
            conn.execute('INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)',
                         (session['user_id'], 'JOB_APPLICATION_SUBMITTED', f'Applied for Job ID: {job_id} using secure upload.'))
            
            # Generate Career Intelligence Report
            companies_rows = conn.execute('SELECT DISTINCT company_name FROM jobs WHERE company_name IS NOT NULL AND company_name != "" ORDER BY company_name').fetchall()
            companies_list = [c['company_name'] for c in companies_rows]
            if not companies_list:
                companies_list = ["Google", "Amazon", "Microsoft", "Zoho", "Freshworks"]
            
            try:
                report_data = generate_career_report(
                    resume_text=resume_text,
                    job_title=job['title'],
                    job_desc=job['description'],
                    required_skills_str=job['required_skills'],
                    companies_list=companies_list
                )
                conn.execute('''
                    INSERT INTO career_intelligence (application_id, report_json)
                    VALUES (?, ?)
                ''', (application_id, json.dumps(report_data)))
            except Exception as e:
                print(f"[Career Intelligence Integration Error] {e}")
            
            conn.commit()
            conn.close()
            flash('Successfully applied! Check your dashboard for the status. A new Career Intelligence report is ready!', 'success')
            return redirect(url_for('freelancer_dashboard'))
            
    conn.close()
    return render_template('apply_job.html', job=job)


@app.route('/client/freelancer/<int:freelancer_id>')
def view_freelancer_profile(freelancer_id):
    if session.get('role') != 'client': 
        return redirect(url_for('login'))
        
    conn = get_db_connection()
    freelancer = conn.execute('SELECT * FROM users WHERE id = ? AND role = \'freelancer\'', (freelancer_id,)).fetchone()
    conn.close()
    
    if not freelancer:
        return "Freelancer profile not found", 404
        
    return render_template('view_freelancer_profile.html', freelancer=freelancer)


@app.route('/uploads/<path:filename>')
def serve_upload(filename):
    if not session.get('user_id'): 
        return redirect(url_for('login'))
    return send_from_directory(app.config['UPLOAD_FOLDER'], filename)


@app.route('/admin/dashboard')
def admin_dashboard():
    if session.get('role') != 'admin':
        return redirect(url_for('login'))
        
    conn = get_db_connection()
    
    # Query database platform stats
    freelancers_count = conn.execute("SELECT COUNT(*) FROM users WHERE role = 'freelancer'").fetchone()[0]
    clients_count = conn.execute("SELECT COUNT(*) FROM users WHERE role = 'client'").fetchone()[0]
    jobs_count = conn.execute("SELECT COUNT(*) FROM jobs").fetchone()[0]
    apps_count = conn.execute("SELECT COUNT(*) FROM applications").fetchone()[0]
    shortlisted_count = conn.execute("SELECT COUNT(*) FROM applications WHERE status = 'Shortlisted'").fetchone()[0]
    
    # Query all users list
    users = conn.execute("SELECT id, username, role, name, company_name FROM users ORDER BY id DESC").fetchall()
    
    # Query all jobs list
    jobs = conn.execute('''
        SELECT j.id, j.title, j.company_name, j.required_skills, 
               (SELECT COUNT(*) FROM applications a WHERE a.job_id = j.id) as app_count 
        FROM jobs j ORDER BY j.created_at DESC
    ''').fetchall()
    
    # Query security audit logs
    audit_logs = conn.execute('''
        SELECT l.id, u.username, l.action, l.details, l.created_at 
        FROM audit_logs l 
        LEFT JOIN users u ON l.user_id = u.id 
        ORDER BY l.created_at DESC LIMIT 50
    ''').fetchall()
    
    conn.close()
    return render_template('admin_dashboard.html',
                           freelancers_count=freelancers_count,
                           clients_count=clients_count,
                           jobs_count=jobs_count,
                           apps_count=apps_count,
                           shortlisted_count=shortlisted_count,
                           users=users,
                           jobs=jobs,
                           audit_logs=audit_logs)


# --- Career Intelligence Routes ---
@app.route('/career_intelligence')
def career_intelligence_list():
    if not session.get('user_id') or session.get('role') != 'freelancer':
        return redirect(url_for('login'))
        
    conn = get_db_connection()
    apps = conn.execute('''
        SELECT a.id, a.job_id, j.title as job_title, j.company_name, a.status, a.created_at, ci.report_json
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        LEFT JOIN career_intelligence ci ON ci.application_id = a.id
        WHERE a.freelancer_id = ?
        ORDER BY a.created_at DESC
    ''', (session['user_id'],)).fetchall()
    
    apps_with_scores = []
    for app_row in apps:
        app_dict = dict(app_row)
        if app_dict['report_json']:
            try:
                report_data = json.loads(app_dict['report_json'])
                app_dict['overall_score'] = report_data['resume_match_score']['overall']
            except:
                app_dict['overall_score'] = None
        else:
            app_dict['overall_score'] = None
        apps_with_scores.append(app_dict)
        
    conn.close()
    return render_template('career_intelligence.html', applications=apps_with_scores)


@app.route('/career_intelligence/report/<int:application_id>')
def career_intelligence_report(application_id):
    if not session.get('user_id'):
        return redirect(url_for('login'))
        
    conn = get_db_connection()
    app_data = conn.execute('''
        SELECT a.id, a.freelancer_id, a.job_id, a.name as candidate_name, a.resume_text,
               j.title as job_title, j.company_name, j.description as job_desc, j.required_skills
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.id = ?
    ''', (application_id,)).fetchone()
    
    if not app_data:
        conn.close()
        return "Application not found", 404
        
    if session.get('role') != 'admin' and (session.get('role') != 'freelancer' or session.get('user_id') != app_data['freelancer_id']):
        conn.close()
        return "Unauthorized access", 403
        
    ci_row = conn.execute('SELECT * FROM career_intelligence WHERE application_id = ?', (application_id,)).fetchone()
    
    if not ci_row:
        companies_rows = conn.execute('SELECT DISTINCT company_name FROM jobs WHERE company_name IS NOT NULL AND company_name != "" ORDER BY company_name').fetchall()
        companies_list = [c['company_name'] for c in companies_rows]
        if not companies_list:
            companies_list = ["Google", "Amazon", "Microsoft", "Zoho", "Freshworks"]
            
        report_data = generate_career_report(
            resume_text=app_data['resume_text'],
            job_title=app_data['job_title'],
            job_desc=app_data['job_desc'],
            required_skills_str=app_data['required_skills'],
            companies_list=companies_list
        )
        
        conn.execute('INSERT INTO career_intelligence (application_id, report_json) VALUES (?, ?)',
                     (application_id, json.dumps(report_data)))
        conn.commit()
        report_json = json.dumps(report_data)
    else:
        report_json = ci_row['report_json']
        
    report_data = json.loads(report_json)
    conn.close()
    
    return render_template('career_report.html', report=report_data, application=app_data)


@app.route('/career_intelligence/regenerate_questions/<int:application_id>', methods=['POST'])
def regenerate_questions(application_id):
    if not session.get('user_id') or session.get('role') != 'freelancer':
        return json.dumps({"error": "Unauthorized"}), 403
        
    conn = get_db_connection()
    app_data = conn.execute('''
        SELECT a.id, a.freelancer_id, a.resume_text, j.title as job_title, j.required_skills
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.id = ?
    ''', (application_id,)).fetchone()
    
    if not app_data or app_data['freelancer_id'] != session['user_id']:
        conn.close()
        return json.dumps({"error": "Unauthorized"}), 403
        
    ci_row = conn.execute('SELECT * FROM career_intelligence WHERE application_id = ?', (application_id,)).fetchone()
    if not ci_row:
        conn.close()
        return json.dumps({"error": "Report not found"}), 404
        
    report_data = json.loads(ci_row['report_json'])
    
    api_key = os.environ.get("GEMINI_API_KEY")
    new_questions = None
    if api_key:
        try:
            client = genai.Client()
            prompt = f"Generate 15 interview questions for a {app_data['job_title']} role, based on this resume:\n{app_data['resume_text']}\nReturn a JSON matching: {{'technical': [], 'programming': [], 'projects': [], 'hr': [], 'problem_solving': []}}"
            response = client.models.generate_content(
                model='gemini-2.0-flash',
                contents=prompt,
                config=types.GenerateContentConfig(
                    response_mime_type="application/json",
                ),
            )
            new_questions = json.loads(response.text.strip())
        except Exception as e:
            print(f"Error calling Gemini for questions: {e}")
            
    if not new_questions:
        new_questions = {
            "technical": [
                f"How do you manage memory and state in {app_data['required_skills'].split(',')[0]}?",
                "Can you walk us through the compilation/execution flow of your primary programming language?",
                "What is the difference between SQL and NoSQL database structures?"
            ],
            "programming": [
                "Write a function to return the nth Fibonacci number optimized for O(n) space.",
                "How would you search for a value in a sorted rotated array?"
            ],
            "projects": [
                "Tell us about a technical architecture design decision you made in your projects.",
                "How do you test your code to ensure bug-free deployment?"
            ],
            "hr": [
                "Where do you see your career heading in the next five years?",
                "How do you handle working with a team member who holds different technical views?"
            ],
            "problem_solving": [
                "If an external API service we depend on is down, how do you handle it in the application?",
                "Describe how you would design a rate limiter for an public API."
            ]
        }
        
    report_data["interview_questions"] = new_questions
    conn.execute('UPDATE career_intelligence SET report_json = ? WHERE application_id = ?',
                 (json.dumps(report_data), application_id))
    conn.commit()
    conn.close()
    
    return json.dumps(new_questions)


@app.route('/career_intelligence/simulate/<int:application_id>', methods=['POST'])
def simulate_career(application_id):
    if not session.get('user_id') or session.get('role') != 'freelancer':
        return json.dumps({"error": "Unauthorized"}), 403
        
    conn = get_db_connection()
    app_data = conn.execute('''
        SELECT a.id, a.freelancer_id, j.required_skills
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.id = ?
    ''', (application_id,)).fetchone()
    
    if not app_data or app_data['freelancer_id'] != session['user_id']:
        conn.close()
        return json.dumps({"error": "Unauthorized"}), 403
        
    ci_row = conn.execute('SELECT report_json FROM career_intelligence WHERE application_id = ?', (application_id,)).fetchone()
    if not ci_row:
        conn.close()
        return json.dumps({"error": "Report not found"}), 404
        
    report_data = json.loads(ci_row['report_json'])
    
    req_data = request.get_json() or {}
    simulated_skills = req_data.get('simulated_skills', [])
    
    companies_rows = conn.execute('SELECT DISTINCT company_name FROM jobs WHERE company_name IS NOT NULL AND company_name != "" ORDER BY company_name').fetchall()
    companies_list = [c['company_name'] for c in companies_rows]
    if not companies_list:
        companies_list = ["Google", "Amazon", "Microsoft", "Zoho", "Freshworks"]
        
    conn.close()
    
    simulated_data = recalculate_simulated_report(report_data, simulated_skills, app_data['required_skills'], companies_list)
    return json.dumps(simulated_data)


@app.route('/career_intelligence/download/<int:application_id>')
def download_pdf_report(application_id):
    if not session.get('user_id'):
        return redirect(url_for('login'))
        
    conn = get_db_connection()
    app_data = conn.execute('''
        SELECT a.id, a.freelancer_id, a.name as candidate_name, j.title as job_title, j.company_name
        FROM applications a
        JOIN jobs j ON a.job_id = j.id
        WHERE a.id = ?
    ''', (application_id,)).fetchone()
    
    if not app_data:
        conn.close()
        return "Application not found", 404
        
    if session.get('role') != 'admin' and (session.get('role') != 'freelancer' or session.get('user_id') != app_data['freelancer_id']):
        conn.close()
        return "Unauthorized access", 403
        
    ci_row = conn.execute('SELECT report_json FROM career_intelligence WHERE application_id = ?', (application_id,)).fetchone()
    conn.close()
    
    if not ci_row:
        return "Report not generated yet", 404
        
    report_data = json.loads(ci_row['report_json'])
    
    pdf_dir = os.path.join(app.config['UPLOAD_FOLDER'], 'reports')
    os.makedirs(pdf_dir, exist_ok=True)
    pdf_filename = f"career_report_{application_id}.pdf"
    pdf_filepath = os.path.join(pdf_dir, pdf_filename)
    
    generate_pdf_report(
        report_data=report_data,
        job_title=app_data['job_title'],
        company_name=app_data['company_name'],
        candidate_name=app_data['candidate_name'],
        output_path=pdf_filepath
    )
    
    return send_from_directory(pdf_dir, pdf_filename, as_attachment=True)


if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
