# AI Career Intelligence Engine — Core Java REST Backend

A standalone, framework-free **Core Java REST API server** migrating the backend of the AI Career Intelligence Engine / AI Job Screening Platform from Python Flask to Core Java.

Built with **Java standard library HTTP server (`com.sun.net.httpserver`)**, native **`java.net.http.HttpClient`**, and **JDBC** without Spring Boot or external server containers.

---

## 1. Project Overview & Purpose

The **AI Career Intelligence Engine** is a recruitment and candidate intelligence system that helps hiring teams review applications using semantic AI screening, while empowering candidates with skill analysis, company alignment scores, and interview roadmaps.

This project migrates backend APIs from Python Flask to Core Java while preserving:
- The existing HTML5, CSS3, JavaScript, and Bootstrap 5 frontend design.
- The shared SQLite database (`job_screening.db`) and its existing records.
- Google Gemini AI integration for semantic resume evaluation.
- Enterprise security auditing in SQLite `audit_logs`.

---

## 2. Main Features Actually Implemented

1. **Standalone Core Java REST Server**:
   - Built on `com.sun.net.httpserver.HttpServer` with a 10-thread fixed executor.
   - Configurable port hierarchy (CLI argument -> `APP_PORT` -> `SERVER_PORT` -> `PORT` -> `app.properties` -> default `8081`).
   - Clean routing, JSON response formatting, CORS headers, and graceful JVM shutdown hooks.
2. **SQLite Database Access via JDBC**:
   - Direct JDBC connectivity via `org.sqlite.JDBC` without ORM overhead.
   - Dual-mode support: Read-Write (`DatabaseManager.getConnection()`) and optimized Read-Only (`DatabaseManager.getReadOnlyConnection()`) with WAL mode and 5000ms busy timeouts.
3. **Google Gemini AI Semantic Screening**:
   - Integrated with Google's active `gemini-3.8-flash` model using native Java HTTP/1.1 client.
   - Evaluates resume text semantically against job requirements, returning structured decisions (`Shortlisted` vs `Application Rejected`) and explanatory feedback.
   - Automatic offline fallback to skill keyword density scoring if the Gemini API key is missing or the external API times out.
4. **Candidate Screening Results & Verification**:
   - Querying individual application screening results with candidate access authorization checks.
   - Querying shortlisted applicants for client dashboards with client job-ownership verification.
   - Automated audit event logging into the `audit_logs` table (`CANDIDATE_SCREENED`).
5. **Frontend REST Client Integration**:
   - Centralized Vanilla JS client (`static/api.js`) targeting `http://localhost:8081`.
   - Real-time engine status badge in global navigation/footer.
   - Interactive instant AI pre-screening panel on the job application page.
   - Live candidate verification on client job review pages.

---

## 3. Technology Stack

| Layer | Technology | Version / Notes |
| :--- | :--- | :--- |
| **Backend Language** | Java (Core Java / Standard Library) | JDK 17+ |
| **HTTP Server** | `com.sun.net.httpserver.HttpServer` | Built into Java SE (Zero Spring Boot) |
| **HTTP Client** | `java.net.http.HttpClient` | Built into Java SE (configured for HTTP/1.1) |
| **Database** | SQLite via JDBC | SQLite 3 (`job_screening.db`) |
| **JDBC Driver** | `sqlite-jdbc` | 3.45.3.0 (`lib/sqlite-jdbc-3.45.3.0.jar`) |
| **Logging** | SLF4J API + Simple | 2.0.12 (`lib/slf4j-api-2.0.12.jar`, `lib/slf4j-simple-2.0.12.jar`) |
| **AI Provider** | Google Gemini REST API | `gemini-3.8-flash` |
| **Frontend** | HTML5, CSS3, Vanilla JS, Bootstrap | Bootstrap 5.3, Swiper 11, Chart.js |

---

## 4. Project Folder Structure

```text
AI-Career-Intelligence-java/
├── java-backend/                      # Core Java Migration Project
│   ├── src/
│   │   └── com/aijobscreening/
│   │       ├── Main.java              # REST server entry point & routing
│   │       ├── ai/                    # Gemini API integration & tests
│   │       │   ├── GeminiClient.java  # Native HTTP client for Google Gemini
│   │       │   ├── GeminiConfig.java  # API key & model configuration
│   │       │   ├── GeminiService.java # Semantic screening & keyword fallback
│   │       │   ├── GeminiTest.java    # Gemini integration test suite
│   │       │   └── ScreeningTest.java # End-to-end screening verification suite
│   │       ├── controller/            # REST API endpoint handlers
│   │       │   ├── HealthController.java     # GET /api/test
│   │       │   └── ScreeningController.java  # /api/screening/* endpoints
│   │       ├── database/              # SQLite JDBC configuration & DAOs
│   │       │   ├── DatabaseConfig.java       # Database path & property loader
│   │       │   ├── DatabaseConnectionTest.java # JDBC connection test
│   │       │   ├── DatabaseManager.java      # Connection factory
│   │       │   └── ScreeningDao.java         # SQL queries & audit logging
│   │       ├── model/                 # Data transfer objects
│   │       │   └── ScreeningEvaluation.java  # Screening result entity
│   │       ├── service/               # Application business logic
│   │       │   └── ScreeningService.java     # Screening workflow & authorization
│   │       └── util/                  # Shared utilities
│   │           └── HttpResponseUtil.java     # JSON & CORS response helpers
│   ├── config/
│   │   ├── app.properties             # Server port & application settings
│   │   └── db.properties              # SQLite JDBC connection properties
│   ├── lib/                           # JAR dependencies (sqlite-jdbc, slf4j)
│   ├── bin/                           # Compiled Java .class files (git ignored)
│   └── README.md                      # This documentation guide
├── static/
│   ├── style.css                      # Design system & dark mode CSS
│   └── api.js                         # Centralized Java REST client
├── templates/                         # Frontend HTML templates (17 pages)
├── uploads/                           # Uploaded PDF resumes and reports
├── job_screening.db                   # Existing SQLite database file
├── .env                               # Local secrets (GEMINI_API_KEY) - git ignored
├── .env.example                       # Safe environment template
├── .gitignore                         # Excludes secrets, binaries, and caches
└── app.py                             # Original Python Flask backup reference
```

---

## 5. Java Prerequisites & Required Dependencies

### Prerequisites
- **Java Development Kit (JDK)**: JDK 17 or higher.
  Verify installation:
  ```powershell
  javac -version
  java -version
  ```

### Dependencies
All required external JAR libraries are bundled in `java-backend/lib/`:
- `sqlite-jdbc-3.45.3.0.jar`
- `slf4j-api-2.0.12.jar`
- `slf4j-simple-2.0.12.jar`

No Maven or Gradle installation is required. Standard `javac` and `java` commands handle compilation and execution.

---

## 6. How to Configure the Gemini API Key Securely

1. Create or verify the `.env` file in the repository root directory (copy from `.env.example` if not present):
   ```text
   GEMINI_API_KEY=your_actual_gemini_api_key_here
   ```
2. The key is automatically discovered by `GeminiConfig.java` in the following order:
   - System environment variable `GEMINI_API_KEY`
   - `.env` file in the workspace root
   - `java-backend/.env`
3. **Security Safeguards**:
   - `.env` is listed in `.gitignore` and is never committed to Git.
   - Raw keys are never logged or returned by API endpoints. The `/api/ai/status` endpoint exposes only masked representations (e.g., `AQ.Ab8...62qg`).

---

## 7. How to Configure the SQLite Database Path

The database configuration is specified in `java-backend/config/db.properties`:
```properties
db.url=jdbc:sqlite:../job_screening.db
db.journal_mode=WAL
db.busy_timeout=5000
```
- When the server is run from `java-backend/`, it resolves `../job_screening.db` (the root database).
- When the server is run from the workspace root, `DatabaseConfig.java` automatically falls back to `./job_screening.db`.
- Alternatively, override the path via the `DB_URL` environment variable:
  ```powershell
  $env:DB_URL="jdbc:sqlite:D:/Chrome Downloads/AI-Career-Intelligence-java/job_screening.db"
  ```

---

## 8. How to Compile & Run the Java Backend

Run all commands from the `java-backend/` directory:

### Step 1: Compile Java Source Code
```powershell
# Windows (PowerShell)
cd "d:\Chrome Downloads\AI-Career-Intelligence-java\java-backend"
javac -cp "lib/*" -d bin (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
```

```bash
# Linux / macOS (Bash)
cd java-backend
javac -cp "lib/*" -d bin $(find src -name "*.java")
```

### Step 2: Start the Core Java HTTP Server
```powershell
# Windows (PowerShell)
java -cp "bin;lib/*" com.aijobscreening.Main 8081
```

```bash
# Linux / macOS (Bash)
java -cp "bin:lib/*" com.aijobscreening.Main 8081
```

**Expected Startup Output:**
```text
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

---

## 9. How to Open and Use the Frontend

The frontend templates connect directly to the Core Java server via `static/api.js`:

1. **Start the Frontend**:
   With the Python backup server running on port 5000 (`python app.py`), open your browser to:
   ```text
   http://localhost:5000/
   ```
2. **Verify Java REST Engine Connection**:
   Check the page footer: the badge displays:
   `Core Java Engine: Live (Port 8081)`
   Check the browser console (F12 -> Console):
   `[AIJobScreening] Connected to Core Java REST Server at http://localhost:8081`
3. **Use Live AI Pre-Screening**:
   - Navigate to any job application page (e.g. `http://localhost:5000/freelancer/apply/11`).
   - Click **Instant AI Pre-Screening (Java REST Engine)**.
   - Paste resume skills or summary text and click **Evaluate via Core Java API**.
   - The result (`Shortlisted` vs `Application Rejected`) and AI rationale appear instantly from the Core Java backend.
4. **View Screening Results**:
   - In the Freelancer Dashboard (`/freelancer/dashboard`), click **AI Result** on any application row to view the detailed evaluation modal served by Java's `/api/screening/result/{id}`.

---

## 10. Implemented API Endpoints & Request Formats

### 1. Health Check
- **Endpoint**: `GET /api/test`
- **Response** (`200 OK`):
  ```json
  {
    "status": "ok",
    "message": "Java REST API is running"
  }
  ```

### 2. AI Status Check
- **Endpoint**: `GET /api/ai/status`
- **Response** (`200 OK`):
  ```json
  {
    "status": "ok",
    "provider": "Google Gemini",
    "model": "gemini-3.8-flash",
    "configured": true,
    "masked_key": "AQ.Ab8...62qg"
  }
  ```

### 3. Semantic Resume Screening Evaluation
- **Endpoint**: `POST /api/screening/evaluate`
- **Headers**: `Content-Type: application/json`
- **Request Body**:
  ```json
  {
    "job_id": 11,
    "resume_text": "Software engineer with 4 years experience in Java, Python, and microservices.",
    "application_id": 4,
    "user_id": 1
  }
  ```
- **Response** (`200 OK`):
  ```json
  {
    "status": "success",
    "job_id": 11,
    "job_title": "Software Engineer",
    "company_name": "Google",
    "decision": "Shortlisted",
    "is_shortlisted": true,
    "reason": "The candidate has demonstrated strong proficiency in Java, Python, and microservices.",
    "provider": "Gemini AI (Semantic)",
    "application_id": 4
  }
  ```
- **Error Responses**:
  - `400 Bad Request`: `{"status":"error","message":"Job with ID 99999 not found."}`
  - `400 Bad Request`: `{"status":"error","message":"Missing required field: resume_text"}`

### 4. Get Application Screening Result
- **Endpoint**: `GET /api/screening/result/{applicationId}?user_id={userId}`
- **Response** (`200 OK`):
  ```json
  {
    "status": "success",
    "application_id": 4,
    "job_id": 20,
    "candidate_name": "Alice Sharma",
    "job_title": "Backend Software Engineer",
    "company_name": "Uber",
    "screening_status": "Application Rejected",
    "ai_feedback": "python, sql (Keyword Fallback)",
    "created_at": "2026-07-22 19:05:41"
  }
  ```
- **Error Responses**:
  - `404 Not Found`: `{"status":"error","message":"Application with ID 99999 not found."}`
  - `403 Forbidden`: `{"status":"error","message":"Unauthorized access to application screening result."}`

### 5. Get Shortlisted Candidates for a Job
- **Endpoint**: `GET /api/screening/job/{jobId}/candidates?client_id={clientId}`
- **Response** (`200 OK`):
  ```json
  {
    "status": "success",
    "job_id": 11,
    "count": 0,
    "shortlisted_candidates": []
  }
  ```

---

## 11. How to Run Available Tests

All verification tests run directly from the command line without binding to server ports:

### Test 1: SQLite JDBC Connection Test
Verifies read-only connection, active database pragmas, and schema presence:
```powershell
java -cp "bin;lib/*" com.aijobscreening.database.DatabaseConnectionTest
```
*Expected: `[SUCCESS] Database connection established successfully! Found jobs table.`*

### Test 2: Gemini API Integration Test
Verifies live API key authentication, model availability, invalid key handling, and offline fallback:
```powershell
java -cp "bin;lib/*" com.aijobscreening.ai.GeminiTest
```
*Expected: `[SUCCESS] Live Gemini call succeeded.`*

### Test 3: End-to-End AI Screening Test Suite
Runs all 6 screening validation tests:
```powershell
java -cp "bin;lib/*" com.aijobscreening.ai.ScreeningTest
```
**Test Coverage:**
1. Valid semantic screening call via Gemini (`gemini-3.8-flash`).
2. Non-existent Job ID validation (`IllegalArgumentException`).
3. Empty resume text validation (`IllegalArgumentException`).
4. Offline keyword matching fallback when Gemini is unavailable.
5. Reading existing application records from SQLite.
6. Querying shortlisted candidates for client review.

*Expected: `ALL SCREENING & RESULTS INTEGRATION TESTS COMPLETED`*

---

## 12. Known Limitations & Incomplete Features

The following features remain in Flask and are scheduled for upcoming migration steps:

1. **Authentication & Session Management (`/api/auth/*`)**:
   - User registration and login currently rely on Flask session cookies and Werkzeug `scrypt` hashing.
   - Core Java authentication endpoints (`/api/auth/register`, `/api/auth/login`) are not yet implemented.
2. **Job Listings & Job Posting (`/api/jobs/*`)**:
   - Posting new jobs and browsing all job listings are currently handled by Flask.
3. **Multipart PDF File Upload (`/api/upload/*`)**:
   - The Java backend currently evaluates extracted resume text via JSON (`POST /api/screening/evaluate`). Direct multipart PDF parsing in Java requires a lightweight PDF stream reader.
4. **Career Intelligence Assessment & Simulator (`/api/career/*`)**:
   - 4-week learning roadmap generation, dynamic what-if upskilling simulation, and PDF assessment compilation (`career_intelligence.py`) remain on Flask.
