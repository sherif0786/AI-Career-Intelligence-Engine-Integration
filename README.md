# AI-Powered Micro-Freelancing & Career Intelligence Platform

[![Python Version](https://img.shields.io/badge/python-3.8%2B-blue.svg)](https://www.python.org/)
[![Flask Version](https://img.shields.io/badge/flask-3.0.3-green.svg)](https://flask.palletsprojects.com/)
[![LLM Model](https://img.shields.io/badge/AI_Model-Gemini_2.0_Flash-orange.svg)](https://deepmind.google/technologies/gemini/)
[![Database](https://img.shields.io/badge/database-SQLite-blue.svg)](https://www.sqlite.org/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://opensource.org/licenses/MIT)

An advanced, visually stunning full-stack Python application designed for modern hiring support and AI-driven candidate upskilling. Inspired by the real-world hiring standards of top-tier tech companies like Intuit India, this platform combines a lightweight, role-based backend (Flask, SQLite) with a **Premium AI-Dashboard User Interface** featuring custom glassmorphism styling, animated hover states, real-time upskilling simulation, and automatically compiled PDF career assessments.

---

## 📖 Table of Contents
- [Project Overview](#-project-overview)
- [Key Features](#-key-features)
- [System Architecture](#-system-architecture)
- [File & Folder Structure](#-file--folder-structure)
- [Role-Based Access Control](#-role-based-access-control)
- [AI Engine & Screening Logic](#-ai-engine--screening-logic)
- [How to Set Up & Run](#-how-to-set-up--run)
- [Demo User Logins](#-demo-user-logins)
- [UI/UX & Design System](#-uiux--design-system)
- [License](#-license)

---

## 🎯 Project Overview

This platform is a lightweight, corporate-style recruitment system designed to assist hiring managers in reviewing freelance applications for technical roles, while simultaneously empowering freelancers to understand and close their skill gaps. 

Rather than relying purely on static resumes, the platform employs **Semantic AI Candidate Screening** (powered by the official Google GenAI SDK and `gemini-2.0-flash`) to parse PDF resumes, evaluate match criteria, and automatically shortlist applicants matching >= 75% of the requirements. For shortlisted candidates, the platform builds an interactive **Career Intelligence Report** containing personalized learning roadmaps, compatibility scores for top tech companies, mock interview questions, and a downloadable PDF report.

---

## 🚀 Key Features

*   🧠 **Semantic AI Resume Screening**: Parses PDF resumes using `PyPDF2` and performs semantic analysis using Gemini 2.0 Flash to evaluate candidate capabilities against job requirements (with a robust fallback to keyword density matching if the API key is not configured).
*   📊 **Career Intelligence Engine**: Generates complete JSON career assessments comprising:
    *   **Match Score Breakdown**: Granular scores across technical skills, project portfolios, education, and experience.
    *   **Skill Gap Analysis**: Explicitly details matched, missing, and recommended skills.
    *   **Company Compatibility Matrix**: Computes compatibility scores (from 50% to 98%) mapping the resume against standards for Google, Amazon, Microsoft, Zoho, Freshworks, and more.
    *   **Personalized 4-Week Learning Roadmap**: Weekly topics and actionable objectives to master missing skills.
    *   **Practice Questions Generator**: AI-generated technical, coding, project, behavioral (HR), and system-design questions customized to the candidate's resume.
*   🎮 **Interactive Upskilling Simulator**: Allows freelancers to select and simulate learning missing skills. The dashboard dynamically recalculates and animates changes in match score, company compatibility, and interview readiness.
*   📄 **PDF Report Compilation**: Generates beautiful, styled, multi-page PDF career reports using the `fpdf` library, downloadable directly from the dashboard.
*   🔒 **Enterprise Security Auditing**: Automatically logs and tracks security actions (such as user logins, registration IPs, and profile edits) to an administrative audit log.
*   🌓 **Dynamic Dark/Light Mode**: Full CSS token-based styling transition with glassmorphism overlays and animations built on Bootstrap 5.

---

## 🔄 System & User Workflow

The diagram below illustrates how different roles (Freelancers, Clients, and Admins) interact with the application, database, and the AI screening engine:

```mermaid
flowchart TD
    %% Define styles and classes
    classDef client fill:#3b82f6,stroke:#1d4ed8,stroke-width:2px,color:#fff;
    classDef freelancer fill:#10b981,stroke:#047857,stroke-width:2px,color:#fff;
    classDef system fill:#8b5cf6,stroke:#6d28d9,stroke-width:2px,color:#fff;
    classDef admin fill:#f59e0b,stroke:#b45309,stroke-width:2px,color:#fff;

    %% Client workflow
    subgraph ClientWorkspace ["Client Workspace"]
        A[Post Freelance Job] --> B[Define Skills, Exp & Budget]
        B --> C[(SQLite Database)]
        C --> H[Client Dashboard]
        H -->|Reviews Only| I[Shortlisted Candidates]
        I -->|View Matched Skills| J[Proceed to Interview / Hire]
    end

    %% Freelancer workflow
    subgraph FreelancerWorkspace ["Freelancer Workspace"]
        D[Browse Posted Jobs] --> E[Apply & Upload PDF Resume]
        E --> F[AI Screening & Match Scoring]
        F --> G{Is Candidate Shortlisted?}
        G -->|No| K[Application Rejected]
        G -->|Yes: Score >= 75%| L[Shortlisted status]
        L --> M[Career Intelligence Report]
        M --> N[Simulate Learning & Live Recalculation]
        M --> O[Download Beautiful PDF Report]
    end

    %% Admin workflow
    subgraph AdminWorkspace ["Admin Control Portal"]
        P[Track Statistics] --> Q[Monitor Registered Users]
        Q --> R[Review Security Audit Logs]
    end

    %% System orchestration
    E -->|Triggers PDF Extraction| F
    C -->|Populates Listings| D
    L -->|Visible in| H
    K -->|Hidden from| H

    class A,B,H,I,J client;
    class D,E,K,L,M,N,O freelancer;
    class F,G,C system;
    class P,Q,R admin;
```

---

## 📂 File & Folder Structure

```
AI-Career-Intelligence-Engine-Integration/
├── .env.example             # Template for environment configurations
├── README.md                # Project documentation (this file)
├── requirements.txt         # Python dependencies
├── app.py                   # Main Flask application and routing logic
├── ai_screening.py          # AI-powered resume text extraction & match scoring
├── career_intelligence.py   # Career assessment report generator & PDF builder
├── database.py              # SQLite database initialization & helper functions
├── seed_data.py             # Generates mock database records and test PDF files
├── verify_gemini.py         # Utility script to test Google GenAI SDK connection
├── static/
│   └── style.css            # Stylesheet with light/dark theme variables and glassmorphism styling
├── templates/               # Jinja2 HTML templates for the frontend
│   ├── base.html            # Main boilerplate layout (header, footer, theme toggler)
│   ├── index.html           # Swiper-based landing homepage
│   ├── login.html           # Authentication login page
│   ├── register.html        # Authentication registration page
│   ├── profile.html         # User profile details and completion tracker
│   ├── client_dashboard.html # Job listing & applicant review workspace for Clients
│   ├── freelancer_dashboard.html # Job discovery & application history for Freelancers
│   ├── career_intelligence.html # List of reports for Freelancers
│   ├── career_report.html   # Detailed multi-page interactive Career Intelligence Report
│   └── ...                  # Other supplementary layouts (post_job, view_freelancer_profile, etc.)
└── uploads/                 # Storage folder for uploaded PDF resumes and generated reports
```

---

## 👥 Role-Based Access Control

The platform features three distinct portal workflows:

| Role | Access Level / Dashboard Features |
| :--- | :--- |
| **Freelancer** | - Browse job listings and view specific requirements.<br>- Complete profile details (with dynamic completeness percentage tracking).<br>- Upload PDF resumes and submit job applications.<br>- View real-time application status (Applied / Shortlisted / Rejected).<br>- Access interactive Career Intelligence reports, simulate upskilling, and download PDF reports. |
| **Client** | - Post freelance jobs (specifying Title, Required Skills, Experience, Budget, and Description).<br>- View job listings and corresponding applicant counts.<br>- Review **only** shortlisted candidates to ensure unbiased, high-quality candidate filtering.<br>- View matching skills highlighted for each applicant. |
| **Admin** | - Monitor global statistics (Total Freelancers, Clients, Jobs, Applications, and Shortlists).<br>- View complete registries of registered users and posted jobs.<br>- Inspect chronological system security audit logs (capturing user IDs, action names, parameters, and IP addresses). |

---

## 🧠 AI Engine & Screening Logic

### 1. Candidate Screening (Shortlisting)
When an application is submitted, the system calls `score_resume()` in [ai_screening.py](file:///c:/Users/mahamed/OneDrive/Documents/AI-Career-Intelligence-Engine-Integration/ai_screening.py):
*   **Semantic Matching (Gemini)**: If `GEMINI_API_KEY` is present, it uses `gemini-2.0-flash` to evaluate the resume's skills, projects, and work history semantically. It understands synonymous technologies (e.g., matching React/Vue if frontend is required, or Django/FastAPI if Python is required). The LLM yields a `Decision: <Shortlisted|Rejected>` and a professional `Reason`.
*   **Keyword Fallback**: If the Gemini API is unavailable or unconfigured, it counts matching keywords from the required skills list against the resume. The candidate is marked as `Shortlisted` if the match percentage is `>= 75%`.

### 2. Career Intelligence Report
If the candidate is shortlisted, the system triggers `generate_career_report()` in [career_intelligence.py](file:///c:/Users/mahamed/OneDrive/Documents/AI-Career-Intelligence-Engine-Integration/career_intelligence.py) to construct the JSON-formatted assessment.
*   **Simulated Learning**: Freelancers can select missing skills on the report page. An AJAX endpoint (`/career_intelligence/simulate/<app_id>`) calls `recalculate_simulated_report()` to incrementally scale and adjust scores deterministicly based on the skills learned.
*   **PDF Generation**: Uses `FPDF` to format and align text, apply page breaks, draw header backgrounds (Neon Mint `#14b8a6`), and structure scores into clean tabular layouts.

---

## ⚡ How to Set Up & Run

### Prerequisites
*   Python 3.8 or higher installed on your machine.
*   A Google Gemini API key (optional, but highly recommended for semantic matches and reports).

### Step 1: Clone the Repository
```bash
git clone https://github.com/your-username/AI-Career-Intelligence-Engine-Integration.git
cd AI-Career-Intelligence-Engine-Integration
```

### Step 2: Install Dependencies
Install all required libraries using `requirements.txt`:
```bash
pip install -r requirements.txt
```

### Step 3: Configure Environment Variables
Create a file named `.env` in the root directory:
```env
GEMINI_API_KEY=your_actual_google_gemini_api_key_here
```
*(If no key is supplied, the platform automatically redirects candidate screening to the local Keyword Fallback engine).*

### Step 4: Verify Gemini Connection (Optional)
Run the verification script to ensure your Gemini API key is configured correctly and has internet access:
```bash
python verify_gemini.py
```

### Step 5: Initialize the Database & Seed Mock Data
Seed the local database with pre-configured jobs for top tech companies (Google, Amazon, Microsoft, etc.), mock user accounts, resumes, applications, and pre-calculated career reports:
```bash
python seed_data.py
```

### Step 6: Start the Server
Run the Flask application:
```bash
python app.py
```
The application will launch on your local host: `http://127.0.0.1:5000/`.

---

## 🔑 Demo User Logins

Use the following seeded accounts to log in and explore different dashboards:

| Account Type | Username | Password | Purpose / Notes |
| :--- | :--- | :--- | :--- |
| **Client (Intuit India)** | `client1` | `password` | Post jobs and view shortlisted applicants. |
| **Freelancer (Shortlisted)** | `alice` | `password` | View pre-generated Career Intelligence report, simulation tools, and PDF downloads. |
| **Freelancer (Rejected)** | `bob` | `password` | View a rejected application status on the freelancer dashboard. |
| **Admin** | `admin1` | `madurai` | Access system statistics, audit logs, and global user tables. |

---

## 🎨 UI/UX & Design System

The application styling is declared in [static/style.css](file:///c:/Users/mahamed/OneDrive/Documents/AI-Career-Intelligence-Engine-Integration/static/style.css) and contains variables for a cohesive theme:
*   **Primary Color Tint**: `#4f46e5` (Light mode Indigo) / `#818cf8` (Dark mode Indigo).
*   **Accent Color**: `#14b8a6` (Neon Mint).
*   **Typography**: Uses *Google Fonts* (`Outfit` for geometric headings and `Inter` for clean body text).
*   **Glassmorphism**: Cards feature `backdrop-filter: blur(15px)` and semi-transparent border indicators (`rgba(255, 255, 255, 0.1)`).
*   **Accessibility**: Deeply integrated Breadcrumbs, explicit Back buttons, and transition ease animations prevent layout shifts.

---

## 📄 License

Distributed under the MIT License. See [LICENSE](LICENSE) for more information.
