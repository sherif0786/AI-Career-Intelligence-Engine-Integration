import sqlite3

DB_PATH = 'job_screening.db'

def get_db_connection():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn

def init_db():
    conn = get_db_connection()
    cursor = conn.cursor()

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT UNIQUE NOT NULL,
            password TEXT NOT NULL,
            role TEXT NOT NULL, 
            company_name TEXT,
            name TEXT,
            headline TEXT,
            bio TEXT
        )
    ''')

    # Try to add the columns to existing database without losing data
    new_columns = [
        "headline TEXT", "bio TEXT", "phone TEXT", "location TEXT",
        "skills TEXT", "education TEXT", "experience TEXT", "projects TEXT",
        "certifications TEXT", "achievements TEXT", "languages TEXT",
        "resume_file TEXT", "social_links TEXT", "career_preferences TEXT",
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
    ]
    
    for col in new_columns:
        try:
            cursor.execute(f'ALTER TABLE users ADD COLUMN {col}')
        except sqlite3.OperationalError:
            pass # Column already exists

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS jobs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            client_id INTEGER NOT NULL,
            company_name TEXT,
            title TEXT NOT NULL,
            description TEXT,
            required_skills TEXT,
            experience TEXT,
            budget TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY(client_id) REFERENCES users(id)
        )
    ''')

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS applications (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            job_id INTEGER NOT NULL,
            freelancer_id INTEGER NOT NULL,
            name TEXT NOT NULL,
            email TEXT NOT NULL,
            resume_filename TEXT,
            resume_text TEXT,
            status TEXT DEFAULT 'Applied', -- 'Shortlisted', 'Rejected'
            matched_skills TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY(job_id) REFERENCES jobs(id),
            FOREIGN KEY(freelancer_id) REFERENCES users(id)
        )
    ''')

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS audit_logs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER,
            action TEXT NOT NULL,
            details TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY(user_id) REFERENCES users(id)
        )
    ''')

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS career_intelligence (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            application_id INTEGER UNIQUE NOT NULL,
            report_json TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY(application_id) REFERENCES applications(id)
        )
    ''')

    conn.commit()
    conn.close()

if __name__ == '__main__':
    init_db()
    print("Simplified Database initialized successfully.")
