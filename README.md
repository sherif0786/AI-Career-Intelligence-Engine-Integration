# AI Career Intelligence & Job Screening Platform

[![Java Version](https://img.shields.io/badge/Java-JDK_17%20%7C%2021%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Architecture](https://img.shields.io/badge/Architecture-Core_Java_REST_APIs-007396?style=for-the-badge&logo=java&logoColor=white)](https://docs.oracle.com/en/java/)
[![Server](https://img.shields.io/badge/Server-Built--in_HttpServer-blue?style=for-the-badge&logo=apache)](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.httpserver/com/sun/net/httpserver/package-summary.html)
[![Framework Free](https://img.shields.io/badge/Framework-Zero_Spring_Boot-brightgreen?style=for-the-badge)](https://docs.oracle.com/en/java/)
[![Database](https://img.shields.io/badge/Database-SQLite_3_via_JDBC-003B57?style=for-the-badge&logo=sqlite&logoColor=white)](https://www.sqlite.org/)
[![AI Integration](https://img.shields.io/badge/AI_Engine-Google_Gemini_API-8E75C2?style=for-the-badge&logo=google&logoColor=white)](https://ai.google.dev/)
[![Frontend](https://img.shields.io/badge/Frontend-HTML5_·_CSS3_·_Bootstrap_5_·_JS-E34F26?style=for-the-badge&logo=html5&logoColor=white)](https://getbootstrap.com/)
[![License](https://img.shields.io/badge/License-MIT-22c55e?style=for-the-badge)](LICENSE)

> A modern, production-grade recruitment and career acceleration platform developed **entirely in Core Java** without high-level frameworks like Spring Boot. It pairs a multi-threaded native Java HTTP REST engine and SQLite database with Google Gemini Generative AI to deliver automated candidate resume screening, skill gap assessments, personalized interview preparation, and dynamic career simulations.

---

## 📋 Table of Contents

- [A. Project Title and Introduction](#a-project-title-and-introduction)
- [B. Key Features](#b-key-features)
- [C. Technology Stack](#c-technology-stack)
- [D. System Architecture](#d-system-architecture)
- [E. How the Project Works](#e-how-the-project-works)
- [F. Project Folder Structure](#f-project-folder-structure)
- [G. Prerequisites](#g-prerequisites)
- [H. Installation and Setup (Windows)](#h-installation-and-setup-windows)
- [I. Configuration and API Key Security](#i-configuration-and-api-key-security)
- [J. REST API Documentation](#j-rest-api-documentation)
- [K. Database Design](#k-database-design)
- [L. Example Usage Walkthrough](#l-example-usage-walkthrough)
- [M. Security Considerations](#m-security-considerations)
- [N. Limitations and Future Improvements](#n-limitations-and-future-improvements)
- [O. Technical Learning Outcomes](#o-technical-learning-outcomes)
- [P. Author](#p-author)
- [Q. License](#q-license)

---

## A. Project Title and Introduction

### AI Career Intelligence & Job Screening Platform

In the contemporary hiring landscape, recruiters drown in hundreds of unstructured PDF resumes for every job opening, making unbiased, efficient screening nearly impossible. Simultaneously, job seekers receive little to no actionable feedback on why their applications were rejected or what skills they must acquire to qualify for their dream positions.

The **AI Career Intelligence & Job Screening Platform** bridges this gap:
1. **For Recruiters**: It eliminates manual resume triage by parsing resumes, matching candidate profiles against exact job criteria using Google Gemini AI, and ranking candidates with objective fit scores.
2. **For Candidates**: It moves beyond traditional job boards by acting as an intelligent career copilot. It diagnoses skill deficiencies, builds step-by-step upskilling roadmaps, generates company-tailored interview practice questions, and lets candidates simulate how acquiring new technologies boosts their hiring odds.
3. **Engineering Integrity**: Built from the ground up using **Core Java (JDK 17/21)**, the project utilizes Java's built-in `com.sun.net.httpserver.HttpServer` and native JDBC drivers. It purposefully avoids heavy runtime abstractions like Spring Boot or external application servers to demonstrate pure, foundational Java systems programming, clean REST API design, concurrent multithreading, and direct SQL execution.

---

## B. Key Features

### 👤 Candidate & User Management
- **Role-Based Authentication**: Distinct portals and permissions for Candidates (Freelancers), Recruiters (Clients), and Administrators.
- **RFC 7914 SCrypt Password Hashing**: Cryptographically secure credential storage via `PasswordUtil.java`.
- **Session Management**: Thread-safe, in-memory token-based session tracking with expiration handling.
- **User Profile Dashboard**: Comprehensive profile management with live profile completion percentage calculation.

### 💼 Job Listings & Requirements
- **Structured Job Postings**: Recruiters define required skills, experience level, salary range, job type, and detailed responsibilities.
- **Search & Filtering**: Filter positions by keyword, employment type (Full-time, Part-time, Contract, Remote), and location.
- **Top Hiring Companies Directory**: Explore verified company profiles, recruitment requirements, and active openings.

### 🤖 AI-Powered Resume & Candidate Screening
- **Native PDF Parsing**: Direct decompression and text extraction of uploaded PDF resumes via pure Java stream processing (`PdfUtil.java`).
- **Semantic Resume Evaluation**: Google Gemini evaluates candidate qualifications against job descriptions, outputting structured match percentages and feedback.
- **Heuristic Fallback Engine**: If an external AI API key is not configured or network calls time out, the system automatically falls back to an internal algorithmic keyword and experience scoring matrix.
- **Objective Fit Scoring**: Generates match scores (0–100%) and categorizes candidates as *Shortlisted*, *Under Review*, or *Rejected*.

### 📊 Deep Career Intelligence & Skill Gap Analysis
- **Radar Competency Breakdown**: Multidimensional scoring across Core Technical Skills, Experience Relevance, Soft Skills, and Educational Alignment.
- **Skill Gap Diagnosis**: Explicitly identifies which required and bonus competencies the applicant is missing.
- **Personalized Learning Roadmap**: Structured, phase-by-phase learning paths with estimated completion hours.
- **Interactive Interview Simulator**: Automatically generates 15 tailored behavioral, technical, and situational interview questions with ideal response hints.
- **Dynamic "What-If" Upskilling Sandbox**: Allows candidates to select newly learned skills and watch their match score recalculate in real-time.

### 🛡️ Administrative & Auditing Controls
- **Live System Analytics**: Real-time KPI counters tracking total registered users, active postings, applications submitted, and screening pass rates.
- **Security Audit Trail**: Logs critical system events (logins, registrations, application submissions) with IP addresses and timestamps in `audit_logs`.

---

## C. Technology Stack

| Technology | Category | Purpose in Project |
|---|---|---|
| **Core Java (JDK 17 / 21+)** | Programming Language | Powers the entire backend architecture, business logic, thread management, and data access layer. |
| **Java Built-in HTTP Server** | Web Server Engine | Lightweight HTTP server (`com.sun.net.httpserver.HttpServer`) handling all incoming HTTP requests without external containers. |
| **Java Executor Thread Pool** | Concurrency | `ThreadPoolExecutor` managing a fixed pool of worker threads for concurrent non-blocking request execution. |
| **Java HttpClient** | Networking | Native asynchronous/synchronous HTTP client (`java.net.http.HttpClient`) for external Google Gemini AI communication. |
| **JDBC (`java.sql.*`)** | Database Connectivity | Direct Java Database Connectivity utilizing parameterized `PreparedStatement` instances to prevent SQL injection. |
| **SQLite 3 (`sqlite-jdbc`)** | Relational Database | Serverless, zero-configuration relational database engine storing all users, jobs, applications, and logs in a single local file. |
| **Google Gemini REST API** | Artificial Intelligence | Generative AI (`gemini-2.0-flash` / `gemini-1.5-flash`) executing semantic candidate evaluation and interview question generation. |
| **HTML5 & Vanilla CSS3** | Frontend Structure & Design | Accessible semantic markup styled with custom glassmorphic tokens, CSS variables, and fluid transitions. |
| **JavaScript (ES6+)** | Frontend Logic | Pure Vanilla JavaScript driving asynchronous Fetch API requests, DOM updates, interactive sandboxes, and authentication guards. |
| **Bootstrap 5** | CSS Framework | Responsive grid layout, navigation utilities, badges, modal dialogs, and offcanvas mobile menus. |
| **Chart.js** | Data Visualization | Renders interactive Radar and Bar charts illustrating candidate competency scores. |

> **Note**: This application is intentionally engineered **without Spring Boot, Maven, Gradle, or Python**. All compilation and runtime workflows run directly through the standard Java Development Kit (`javac` and `java`).

---

## D. System Architecture

```mermaid
flowchart TD
    subgraph ClientLayer["Frontend Client (Browser)"]
        User(["👤 User / Recruiter / Admin"])
        UI["HTML5 / Bootstrap 5 / Vanilla CSS3"]
        JSClient["Vanilla JS & REST Client (static/api.js)"]
    end

    subgraph ServerLayer["Core Java Application Server (Port 8081)"]
        HttpServer["Java Built-in HttpServer (com.sun.net.httpserver)"]
        ThreadPool["Fixed Thread Pool (10 Worker Threads)"]
        StaticRouter["StaticFileHandler (web/ & static/ & uploads/)"]
        APIRouter["REST API Route Contexts (/api/*)"]
        
        subgraph Controllers["Controller Layer"]
            AuthController["AuthController (/api/auth)"]
            JobController["JobController (/api/jobs)"]
            AppController["ApplicationController (/api/applications)"]
            ScreenController["ScreeningController (/api/screening)"]
            CareerController["CareerIntelligenceController (/api/career)"]
            AdminController["AdminController (/api/admin)"]
        end

        subgraph CoreServices["Business Logic & Utility Services"]
            SessionMgr["SessionManager (In-Memory Tokens)"]
            PasswordUtil["PasswordUtil (RFC 7914 SCrypt)"]
            PdfUtil["PdfUtil (Native PDF Stream Decompressor)"]
            CareerService["CareerIntelligenceService (Algorithms & Simulation)"]
            GeminiClient["GeminiClient (java.net.http.HttpClient)"]
        end

        subgraph DAOLayer["Data Access Object (DAO) Layer"]
            DatabaseMgr["DatabaseManager & DatabaseConfig"]
            UserDAO["UserDao"]
            JobDAO["JobDao"]
            AppDAO["ApplicationDao"]
            ScreeningDAO["ScreeningDao"]
            CareerDAO["CareerIntelligenceDao"]
        end
    end

    subgraph DataLayer["Storage & External Services"]
        SQLiteDB[("SQLite Database (job_screening.db)")]
        GeminiAPI["Google Gemini REST API (gemini-2.0-flash)"]
    end

    User -->|Interacts with| UI
    UI -->|Triggers Actions| JSClient
    JSClient -->|HTTP Requests (GET/POST/PUT)| HttpServer
    HttpServer --> ThreadPool
    ThreadPool --> APIRouter
    ThreadPool --> StaticRouter
    
    APIRouter --> AuthController
    APIRouter --> JobController
    APIRouter --> AppController
    APIRouter --> ScreenController
    APIRouter --> CareerController
    APIRouter --> AdminController

    AuthController --> SessionMgr
    AuthController --> PasswordUtil
    AuthController --> UserDAO

    ScreenController --> PdfUtil
    ScreenController --> GeminiClient
    ScreenController --> ScreeningDAO

    CareerController --> CareerService
    CareerService --> GeminiClient
    CareerService --> CareerDAO

    JobController --> JobDAO
    AppController --> AppDAO

    UserDAO --> DatabaseMgr
    JobDAO --> DatabaseMgr
    AppDAO --> DatabaseMgr
    ScreeningDAO --> DatabaseMgr
    CareerDAO --> DatabaseMgr

    DatabaseMgr -->|Direct JDBC (PreparedStatement)| SQLiteDB
    GeminiClient -->|HTTPS JSON (Bearer API Key)| GeminiAPI
```

---

## E. How the Project Works

1. **User Request & Page Delivery**:
   The user navigates to `http://localhost:8081/`. The Java built-in `HttpServer` receives the request and delegates it to `StaticFileHandler`, which reads and streams the corresponding HTML file from `web/` along with static CSS and JS assets from `static/`.
2. **Client-Side Initialization**:
   `layout.js` executes in the browser, inspecting `localStorage` for an active authentication session. It dynamically configures the navigation bar, displays role-specific options (e.g., *Post a Job* for Recruiters, *Career Intelligence* for Candidates), and establishes route guards.
3. **REST API Dispatch**:
   When a user performs an action (such as submitting an application or logging in), `api.js` executes an asynchronous `fetch()` request containing JSON data or form parameters to the appropriate `/api/*` endpoint.
4. **Backend Processing & Authentication**:
   The `HttpServer` assigns the incoming request to an idle thread in the 10-thread pool. The assigned controller (`AuthController`, `JobController`, etc.) parses the request body and verifies security headers.
5. **Business Logic & AI Evaluation**:
   - For applications, `PdfUtil` extracts text content directly from the uploaded resume file.
   - `CareerIntelligenceService` constructs a prompt including the candidate's extracted resume and the job's requirements, then invokes `GeminiClient` via Java 11 `HttpClient`.
   - If the external API call succeeds, the structured JSON response is validated; if offline or unconfigured, an internal heuristic algorithm computes fit scores.
6. **JDBC Database Persistence**:
   The backend retrieves a database connection from `DatabaseManager.getConnection()` and executes parameterized SQL statements via `PreparedStatement`. The results are stored in `job_screening.db`.
7. **JSON Response & Dynamic UI Update**:
   The controller formats the result using `HttpResponseUtil.sendJsonResponse()` with standard HTTP status codes (`200 OK`, `201 Created`, `400 Bad Request`, `401 Unauthorized`). The browser updates the DOM smoothly without requiring a full page refresh.

---

## F. Project Folder Structure

```
AI-Career-Intelligence-java/
├── .env.example                               # Environment variable template
├── .gitignore                                 # Git rules ignoring build artifacts & secrets
├── build_and_run.bat                          # Automated Windows compile and start script
├── job_screening.db                           # SQLite database file containing schemas & seed data
├── README.md                                  # Project documentation
├── run.bat                                    # Quick start script for compiled Java backend
│
├── java-backend/                              # Core Java REST Backend Source Tree
│   ├── bin/                                   # Compiled Java .class bytecode files
│   ├── config/                                # Application configuration properties
│   │   ├── app.properties                     # Server port and runtime options
│   │   └── db.properties                      # JDBC connection strings and database paths
│   ├── lib/                                   # Dependency JARs (Zero Maven/Gradle needed)
│   │   ├── sqlite-jdbc-3.45.3.0.jar           # SQLite JDBC driver
│   │   ├── slf4j-api-2.0.12.jar               # Logging abstraction
│   │   └── slf4j-simple-2.0.12.jar            # Simple logger implementation
│   └── src/com/aijobscreening/                # Java Package Root
│       ├── Main.java                          # Server entry point & route dispatcher
│       ├── FullMigrationTest.java             # End-to-end integration test runner
│       ├── ai/                                # Gemini AI Integration
│       │   ├── GeminiClient.java              # Java HttpClient REST client for Gemini
│       │   └── GeminiConfig.java              # Safe API key resolver & key masking
│       ├── auth/                              # Authentication & Security
│       │   ├── PasswordUtil.java              # RFC 7914 SCrypt password hashing
│       │   ├── SessionManager.java            # In-memory thread-safe session token store
│       │   └── UserSession.java               # Active session model
│       ├── controller/                        # HTTP Context Handlers
│       │   ├── AdminController.java           # System analytics & audit log endpoints
│       │   ├── ApplicationController.java     # Job application & submission endpoints
│       │   ├── AuthController.java            # Login, registration, & logout handlers
│       │   ├── CareerIntelligenceController.java # Career reports & simulation endpoints
│       │   ├── HealthController.java          # Health check endpoint (/api/test)
│       │   ├── JobController.java             # Job listings, search, & posting endpoints
│       │   ├── ProfileController.java         # User profile & resume upload handlers
│       │   ├── ScreeningController.java       # AI resume screening endpoints
│       │   └── StaticFileHandler.java         # Static HTML/CSS/JS file server
│       ├── database/                          # Persistence & DAO Layer
│       │   ├── ApplicationDao.java            # Applications table queries
│       │   ├── CareerIntelligenceDao.java     # Career intelligence reports persistence
│       │   ├── DatabaseConfig.java            # Database path resolution logic
│       │   ├── DatabaseConnectionTest.java    # Read-only JDBC diagnostics utility
│       │   ├── DatabaseManager.java           # Connection factory & table inspector
│       │   ├── JobDao.java                    # Job management queries
│       │   ├── ScreeningDao.java              # Candidate screening data access
│       │   └── UserDao.java                   # User entity queries
│       ├── model/                             # Entity Models
│       │   └── User.java                      # User entity with profile completion logic
│       ├── service/                           # Business Logic Services
│       │   └── CareerIntelligenceService.java # Resume scoring & simulation engine
│       └── util/                              # Shared Utilities
│           ├── HttpResponseUtil.java          # Standardized HTTP JSON/error response sender
│           └── PdfUtil.java                   # Pure Java PDF stream reader & text parser
│
├── web/                                       # Pure HTML5 Frontend Pages
│   ├── index.html                             # Landing page with interactive live sandbox
│   ├── login.html                             # User sign-in interface
│   ├── register.html                          # User registration interface
│   ├── freelancer_dashboard.html              # Candidate dashboard & applications tracker
│   ├── client_dashboard.html                  # Recruiter portal with active postings
│   ├── job_details.html                       # Detailed role descriptions & candidate review
│   ├── apply_job.html                         # Resume submission & screening upload form
│   ├── post_job.html                          # Recruiter role creation form
│   ├── career_intelligence.html               # Candidate assessment overview
│   ├── career_report.html                     # In-depth report with Radar chart & What-If simulator
│   ├── companies.html                         # Directory of hiring organizations
│   ├── profile.html                           # Candidate profile & resume management
│   ├── view_freelancer_profile.html           # Public candidate profile view
│   ├── admin_dashboard.html                   # Platform analytics & security audit log viewer
│   ├── about.html                             # Project mission and architectural overview
│   ├── contact.html                           # Contact form and system FAQ
│   └── js/
│       └── layout.js                          # Shared navbar, offcanvas drawer, & route protection
│
├── static/                                    # Static Web Assets
│   ├── api.js                                 # Unified Fetch REST client
│   └── style.css                              # Glassmorphic stylesheet & CSS custom properties
│
└── uploads/                                   # Local storage for candidate PDF resumes
```

---

## G. Prerequisites

Before installing and executing the platform, ensure the following are installed on your Windows system:

1. **Java Development Kit (JDK 17 or JDK 21+)**
   - Verify by running `javac -version` and `java -version` in PowerShell or Command Prompt.
   - Any standard distribution (Oracle JDK, Eclipse Temurin, Amazon Corretto, Microsoft OpenJDK) is supported.
2. **SQLite JDBC Driver & SLF4J (Included)**
   - The required runtime libraries (`sqlite-jdbc-3.45.3.0.jar`, `slf4j-api-2.0.12.jar`, `slf4j-simple-2.0.12.jar`) are pre-packaged in `java-backend/lib/`. No manual download or package manager installation is necessary.
3. **Google Gemini API Key (Optional but Recommended)**
   - A free API key from [Google AI Studio](https://aistudio.google.com/) enables live semantic AI candidate analysis. If omitted, the system seamlessly operates using its built-in algorithmic heuristic scoring engine.
4. **Modern Web Browser**
   - Google Chrome, Microsoft Edge, Mozilla Firefox, or Brave.

---

## H. Installation and Setup (Windows)

Follow these step-by-step instructions in **Windows PowerShell** or **Command Prompt**:

### Step 1: Clone the Repository
```powershell
git clone https://github.com/sherif0786/AI-Career-Intelligence-Engine-Integration.git
cd AI-Career-Intelligence-Engine-Integration
```

### Step 2: Configure Environment Variables (Optional)
To enable live Google Gemini AI evaluations, set your API key in the current PowerShell terminal:
```powershell
$env:GEMINI_API_KEY="YOUR_GEMINI_API_KEY"
```
*(In standard Windows Command Prompt `cmd`, use: `set GEMINI_API_KEY=YOUR_GEMINI_API_KEY`)*

### Step 3: Compile the Java Backend
Navigate to the `java-backend` folder and compile all source files into the `bin` directory using the pre-packaged libraries:
```powershell
cd java-backend
javac -cp "lib/*" -d bin src/com/aijobscreening/model/*.java src/com/aijobscreening/util/*.java src/com/aijobscreening/database/*.java src/com/aijobscreening/auth/*.java src/com/aijobscreening/ai/*.java src/com/aijobscreening/service/*.java src/com/aijobscreening/controller/*.java src/com/aijobscreening/Main.java
```
*What this does: Invokes the Java compiler (`javac`), includes the SQLite JDBC driver on the compilation classpath (`-cp "lib/*"`), compiles all classes across all packages, and deposits the compiled `.class` files into `java-backend/bin`.*

### Step 4: Start the Java Backend Server
Launch the compiled application on port `8081`:
```powershell
java -cp "bin;lib/*" com.aijobscreening.Main 8081
```

> 💡 **One-Click Convenience**: You can also double-click `build_and_run.bat` in the project root directory. It automatically executes the compilation and startup sequence in a single step.

### Step 5: Verify the Server is Running
When the server starts successfully, the following output appears in your console:
```
==========================================================
  Core Java REST API Server Started Successfully          
==========================================================
  Base URL      : http://localhost:8081
  Test Endpoint : http://localhost:8081/api/test
  Listening on  : 0.0.0.0:8081
  Status        : READY
==========================================================
  Press CTRL+C in this console to stop the server.
```

Verify backend health by visiting `http://localhost:8081/api/test` in your browser. It returns:
```json
{
  "status": "ok",
  "message": "Core Java REST API Server is operational",
  "timestamp": 1728988800000
}
```

### Step 6: Access the Web Application
Open your browser and navigate to:
```
http://localhost:8081/
```
The full single-origin application will load instantly.

---

## I. Configuration and API Key Security

### Gemini API Key Configuration
The backend's `GeminiConfig.java` resolves your Google Gemini API key using the following order of precedence:
1. **JVM System Property**: `-Dgemini.api.key=YOUR_KEY`
2. **Operating System Environment Variable**: `GEMINI_API_KEY`
3. **Local `.env` File**: Located in the root project folder (`GEMINI_API_KEY=YOUR_KEY`)

### Configuring via `.env`
Create a `.env` file in the project root by copying the provided `.env.example`:
```powershell
copy .env.example .env
```
Open `.env` in any text editor and populate your key:
```ini
GEMINI_API_KEY=YOUR_GEMINI_API_KEY
APP_PORT=8081
```

### Security Safeguards
- **Never Commit Secrets**: The project's `.gitignore` explicitly ignores `.env` files to prevent accidental commits to public repositories.
- **Log Masking**: `GeminiConfig.getMaskedKey()` ensures that diagnostic logs only display masked representations (e.g., `AIzaSy...4X9Z`), never revealing raw secret keys in console logs or client-facing responses.
- **Graceful Fallback**: If no key is configured, the server continues normal operation by engaging the internal algorithmic keyword scoring engine.

---

## J. REST API Documentation

All API responses are formatted as standard JSON with appropriate HTTP status codes.

### API Endpoints Reference

| HTTP Method | Route Endpoint | Access Level | Purpose | Input / Parameters |
|---|---|---|---|---|
| `GET` | `/api/test` | Public | Server health verification | None |
| `GET` | `/api/ai/status` | Public | Checks Gemini AI connectivity & active model | None |
| `POST` | `/api/auth/register` | Public | Registers a new candidate or recruiter | JSON: `username`, `password`, `role`, `name`, `company_name` |
| `POST` | `/api/auth/login` | Public | Authenticates user and returns session token | JSON: `username`, `password` |
| `POST` | `/api/auth/logout` | Authenticated | Terminates active user session | Header: `Authorization: Bearer <token>` |
| `GET` | `/api/auth/me` | Authenticated | Retrieves profile of currently logged-in user | Header: `Authorization: Bearer <token>` |
| `GET` | `/api/jobs` | Public | Retrieves open jobs with optional filtering | Query: `q`, `location`, `job_type` |
| `GET` | `/api/jobs/{id}` | Public | Retrieves full details for a specific job | Path: `id` (integer) |
| `GET` | `/api/jobs/companies` | Public | Lists all distinct hiring companies | None |
| `GET` | `/api/jobs/my` | Recruiter | Retrieves jobs posted by current recruiter | Header: `Authorization: Bearer <token>` |
| `POST` | `/api/jobs` | Recruiter | Publishes a new job vacancy | JSON: `title`, `description`, `company`, `location`, `job_type`, `salary`, `requirements`, `skills` |
| `POST` | `/api/applications/apply` | Candidate | Submits a job application with resume | Multipart/form-data: `job_id`, `resume` (PDF) |
| `GET` | `/api/applications/my` | Candidate | Lists all applications submitted by candidate | Header: `Authorization: Bearer <token>` |
| `GET` | `/api/applications/{id}` | Authenticated | Retrieves detailed status of an application | Path: `id` (integer) |
| `POST` | `/api/screening/evaluate` | Recruiter | Triggers AI resume evaluation against job | JSON: `application_id`, `job_id` |
| `GET` | `/api/screening/result/{id}` | Authenticated | Retrieves evaluation results and fit score | Path: `id` (application ID) |
| `GET` | `/api/career/report/{id}` | Candidate | Retrieves comprehensive Career Intelligence report | Path: `id` (application ID) |
| `POST` | `/api/career/simulate/{id}` | Candidate | Recalculates match score with hypothetical skills | JSON: `acquired_skills` (array of strings) |
| `POST` | `/api/career/regenerate-questions/{id}` | Candidate | Generates 15 customized interview questions | Path: `id` (application ID) |
| `GET` | `/api/admin/metrics` | Admin | Retrieves platform counters & screening stats | Header: `Authorization: Bearer <token>` |
| `GET` | `/api/admin/audit-logs` | Admin | Retrieves security audit logs | Header: `Authorization: Bearer <token>` |

---

### Request & Response Examples

#### 1. User Authentication (`POST /api/auth/login`)
**Request**:
```http
POST /api/auth/login HTTP/1.1
Content-Type: application/json

{
  "username": "alice",
  "password": "password"
}
```

**Response (`200 OK`)**:
```json
{
  "status": "success",
  "message": "Login successful",
  "token": "d8f4e19a-3c2b-4e8a-9f12-7a8e5b4c3d2e",
  "user": {
    "id": 1,
    "username": "alice",
    "role": "freelancer",
    "name": "Alice Johnson",
    "email": "alice@example.com",
    "skills": "Java, Python, SQL, REST APIs, Docker",
    "completion_percentage": 90
  }
}
```

#### 2. What-If Upskilling Simulation (`POST /api/career/simulate/{id}`)
**Request**:
```http
POST /api/career/simulate/4 HTTP/1.1
Authorization: Bearer d8f4e19a-3c2b-4e8a-9f12-7a8e5b4c3d2e
Content-Type: application/json

{
  "acquired_skills": ["Kubernetes", "AWS Cloud", "GraphQL"]
}
```

**Response (`200 OK`)**:
```json
{
  "status": "success",
  "original_score": 74,
  "simulated_score": 92,
  "score_boost": 18,
  "hiring_probability": "High",
  "competency_breakdown": {
    "technical_skills": 95,
    "experience_relevance": 88,
    "domain_knowledge": 92,
    "soft_skills": 85
  },
  "feedback": "Acquiring Kubernetes and AWS Cloud closes critical cloud infrastructure skill gaps, qualifying you for Senior Backend Engineer roles."
}
```

---

## K. Database Design

### Why SQLite?
- **Serverless & Zero-Configuration**: SQLite runs in-process inside the JVM without requiring external database servers (like MySQL or PostgreSQL), ensuring the project can be cloned and run instantly on any machine.
- **Relational Integrity**: Supports standard SQL with transactions, foreign keys, and indexes.
- **Portability**: The entire database resides in a single, lightweight file (`job_screening.db`), making it ideal for academic demonstrations and college placement evaluations.

### Connection Architecture
Database access is handled through the **SQLite JDBC Driver** (`org.sqlite.JDBC`) loaded dynamically by `DatabaseManager.java`. Connections are established using parameterized URLs:
```
jdbc:sqlite:job_screening.db
```
All queries utilize **try-with-resources** blocks to guarantee that `Connection`, `PreparedStatement`, and `ResultSet` objects are closed automatically, eliminating connection leaks.

### Database Tables Overview

```mermaid
erDiagram
    users ||--o{ jobs : "posts (clients)"
    users ||--o{ applications : "submits (freelancers)"
    users ||--o{ audit_logs : "triggers"
    jobs ||--o{ applications : "receives"
    applications ||--o{ career_intelligence : "generates"

    users {
        INTEGER id PK
        TEXT username
        TEXT password
        TEXT role
        TEXT name
        TEXT email
        TEXT skills
        TEXT resume_path
        TEXT created_at
    }

    jobs {
        INTEGER id PK
        TEXT title
        TEXT company
        TEXT location
        TEXT job_type
        TEXT salary
        TEXT requirements
        TEXT skills
        INTEGER client_id FK
        TEXT created_at
    }

    applications {
        INTEGER id PK
        INTEGER job_id FK
        INTEGER freelancer_id FK
        TEXT resume_path
        INTEGER match_score
        TEXT status
        TEXT screening_notes
        TEXT created_at
    }

    career_intelligence {
        INTEGER id PK
        INTEGER application_id FK
        INTEGER freelancer_id FK
        TEXT report_json
        TEXT created_at
    }

    audit_logs {
        INTEGER id PK
        INTEGER user_id FK
        TEXT action
        TEXT details
        TEXT ip_address
        TEXT timestamp
    }
```

### Table Specifications
1. **`users`**: Stores candidate, recruiter, and administrator profiles with SCrypt password hashes and skill summaries.
2. **`jobs`**: Stores job vacancy listings, hiring companies, experience requirements, and salary figures.
3. **`applications`**: Tracks candidate applications, resume locations, match scores, and hiring stages (*pending*, *shortlisted*, *rejected*).
4. **`career_intelligence`**: Stores full AI-generated assessment payloads, radar chart statistics, and learning roadmaps in structured JSON format.
5. **`audit_logs`**: Captures security and administrative events for accountability and monitoring.

### Pre-Seeded Demo Accounts
The repository includes pre-populated demo data in `job_screening.db`:

| Role | Username | Password | Purpose |
|---|---|---|---|
| **Candidate (Freelancer)** | `alice` | `password` | Candidate profile with pre-submitted applications and Career Intelligence reports |
| **Recruiter (Client)** | `recruiter` | `password` | Recruiter account with active job postings and candidate lists |
| **Administrator** | `admin` | `admin123` | Platform oversight, system KPI metrics, and audit log inspection |

---

## L. Example Usage Walkthrough

### 1. The Candidate's Journey
1. **Sign In**: Navigate to `http://localhost:8081/login.html` and sign in with `alice` / `password`.
2. **Explore Roles**: Browse through open roles on the **Candidate Dashboard** or filter positions by remote/on-site criteria.
3. **Apply & Upload Resume**: Select a position (e.g., *Senior Backend Java Engineer*), upload a PDF resume, and submit.
4. **Review AI Assessment**: Open the **Career Intelligence Report** to view:
   - Overall Match Score (e.g., 78%).
   - Radar chart illustrating competence in Java, SQL, Cloud Architecture, and Problem Solving.
   - Missing required competencies (e.g., Docker, AWS).
5. **Interactive Upskilling Simulation**: Open the *What-If Simulator* at the bottom of the report, select *Docker* and *AWS*, and hit **Simulate Score**. The platform immediately recalculates the match score (e.g., jumping from 78% to 92%), showing how upskilling elevates the candidate's hiring probability.
6. **Practice Interview**: Click **Practice Interview** to view 15 customized technical and behavioral interview questions tailored to the applied role.

### 2. The Recruiter's Journey
1. **Sign In**: Sign in with `recruiter` / `password`.
2. **Post an Opportunity**: Navigate to `post_job.html` to define role criteria, required skill tags, and compensation.
3. **Review Applicants**: On `client_dashboard.html`, review candidates automatically ranked by AI match percentage.
4. **Inspect Candidate Reports**: View the detailed candidate evaluation to make informed, data-driven shortlisting decisions.

---

## M. Security Considerations

- **SQL Injection Prevention**: 100% of database interactions across all DAOs use parameterized `PreparedStatement` calls. Raw string concatenation in SQL queries is strictly prohibited.
- **RFC 7914 SCrypt Password Hashing**: Passwords are never stored in plaintext. `PasswordUtil.java` hashes passwords using SCrypt with cryptographically secure salts, compatible with standard security industry guidelines.
- **Session Protection**: In-memory session tokens are 128-bit cryptographically secure UUIDs. Tokens are mapped to specific user IDs and validated on every protected API call.
- **Path Traversal Protection**: `StaticFileHandler` validates requested file paths against canonical base directories, preventing directory traversal attacks (`../`).
- **Secret Isolation**: Sensitive credentials (such as `GEMINI_API_KEY`) are managed via environment variables and never logged or exposed to the client.
- **Audit Logging**: Sensitive actions (logins, role changes, applications) trigger automated entries in `audit_logs` tracking user IDs, actions, and client IP addresses.

---

## N. Limitations and Future Improvements

### Current Implementation Strengths
- Fully functional Core Java REST backend running without heavy frameworks.
- Complete end-to-end user journeys for Candidates, Recruiters, and Administrators.
- Active AI integration with Gemini API and resilient algorithmic fallback.

### Future Roadmap
- [ ] **Database Migration**: Add connection pooling (e.g., HikariCP) and migration scripts for enterprise RDBMS (PostgreSQL / MySQL) in multi-node deployments.
- [ ] **OAuth2 & Social Logins**: Support GitHub and LinkedIn single sign-on (SSO).
- [ ] **Real-Time WebSockets**: Introduce live interactive AI mock interview conversations with speech-to-text.
- [ ] **Dockerization**: Provide a lightweight `Dockerfile` wrapping Eclipse Temurin JRE for automated cloud deployments.
- [ ] **Email Notifications**: Integrate SMTP service for automated application status updates.

---

## O. Technical Learning Outcomes

This project demonstrates proficiency across core software engineering and computer science domains:

1. **Foundational Core Java Systems Programming**:
   - Building a RESTful HTTP server utilizing `com.sun.net.httpserver.HttpServer`.
   - Managing concurrent traffic with multi-threaded executor pools (`ThreadPoolExecutor`).
   - Clean object-oriented design and separation of concerns (Model-View-Controller & DAO patterns).
2. **Relational Database Design & JDBC**:
   - Direct database connectivity with SQLite via JDBC.
   - Crafting efficient relational schemas with foreign key relationships.
   - Resource management using Java `try-with-resources`.
3. **External REST Integration**:
   - Integrating third-party Generative AI APIs using Java 11 `HttpClient`.
   - Asynchronous request dispatching and JSON serialization.
4. **Modern Web Engineering**:
   - Clean client-side rendering with Vanilla JavaScript and Fetch API.
   - Responsive UI design using modern CSS tokens and Bootstrap 5.
5. **Applied Security Engineering**:
   - Cryptographic hashing (RFC 7914 SCrypt).
   - Defending against OWASP Top 10 vulnerabilities (SQL Injection, Broken Authentication, Path Traversal).

---

## P. Author

**Mohammed Sherif**  
*Computer Science Engineering Student*  
- **GitHub**: [https://github.com/sherif0786](https://github.com/sherif0786)

---

## Q. License

This project is open-source and available under the terms of the [MIT License](LICENSE).
