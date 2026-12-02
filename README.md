# EduRank API

A **Spring Boot REST API** for an online entrance exam and university admission workflow.
Students register, take a timed multiple-choice exam, rank their preferred majors and receive
a placement. Administrators manage questions, majors and exam settings, run the admission
calculation and approve or reject results.

> Backend only. There is no frontend in this repository. Use Swagger UI, curl or Postman to call the API.

---

## Key Features

**Authentication and authorization**
- Registration and login with **JWT** (HS256, configurable expiry); passwords hashed with **BCrypt**
- Roles `STUDENT` and `ADMIN`: URL rules plus method-level checks (`@PreAuthorize`)
- Ownership checks: a student can only see or submit their own sessions, answers and results
- The role is loaded from the database on every request, so role changes apply immediately
- Secrets are supplied through environment variables, and startup fails if the JWT secret is missing or weak

**Exam engine**
- Random questions per session (count configurable), server-side timer and remaining time
- Correct answers are never sent to students during the exam
- One exam per student: an active session is resumed, and a finished or expired one cannot be retaken
- Score = percentage of correct answers (0–100), compared against a configurable passing score
- A scheduled job closes abandoned sessions after the time limit
- Row-level locks prevent double start and double submit

**Admission workflow**
- Students choose majors in priority order (validated against existing majors)
- Allocation:
  - only students with a score ≥ the passing score take part;
  - they are processed by score (ties broken by FIN);
  - each gets their first choice that still has places.
- Quotas are fixed capacities, so the calculation can be re-run with the same result
- Admins approve or reject placements

**Administration and reporting**
- CRUD for questions and majors. Items that are in use are protected from deletion, and renaming a major updates students' choices.
- Exam configuration; statistics (participants, admitted students, average/highest/lowest score)
- Audit log (logins, failed logins, exam start/submit/expiry)
- Ranking with masked FIN codes for other students

**Quality**
- DTOs for all responses; Bean Validation on all requests with field-level error messages
- Consistent JSON errors with correct status codes (400/401/403/404/409)
- Unit and integration tests (28 tests; no external database needed)
- OpenAPI / Swagger UI

---

## Technologies

| Technology | Usage |
|---|---|
| Java 17 | Language |
| Spring Boot 3.5 | Application framework |
| Spring Web (MVC) | REST controllers |
| Spring Security 6 | Stateless JWT security, role-based access, method security |
| JJWT 0.11.5 | JWT creation and validation |
| Spring Data JPA / Hibernate | ORM and repositories |
| PostgreSQL | Database |
| Bean Validation | Request validation |
| springdoc-openapi | Swagger UI / OpenAPI 3 |
| Spring Scheduling | Automatic exam expiry |
| Lombok | Boilerplate reduction |
| JUnit 5, Mockito, MockMvc, H2 | Tests |
| Maven | Build |

---

## Architecture

```mermaid
flowchart LR
    C[HTTP client] --> F[JwtFilter] --> S[SecurityConfig<br/>URL + method rules]
    S --> CT[Controllers<br/>validation only]
    CT --> SV[Services<br/>business logic, @Transactional]
    SV --> R[Spring Data JPA repositories]
    R --> DB[(PostgreSQL)]
    SCH[ExamSchedulerService] --> SV
    EH[GlobalExceptionHandler] -.-> CT
```

```
edurank/src/main/java/com/ilgarscode/edurank/
├── config/       AdminBootstrap (first admin), OpenApiConfig
├── controller/   REST endpoints (thin)
├── service/      ExamService, AdmissionService, StudentService, AuthService, ...
├── repository/   Spring Data JPA repositories
├── entity/       JPA entities and enums (Role, AdmissionStatus, ExamStatus, AuditAction)
├── dto/          request/response records
├── security/     JwtFilter, JwtService, SecurityConfig, CurrentUser
└── exception/    custom exceptions + GlobalExceptionHandler
```

---

## Database Design

The schema is created and updated by Hibernate (`ddl-auto=update`).

```mermaid
erDiagram
    STUDENT ||--o{ EXAM_SESSION : takes
    STUDENT ||--o{ STUDENT_CHOICES : "majors in priority order"
    EXAM_SESSION ||--o{ EXAM_SESSION_QUESTION : "assigned questions"
    EXAM_SESSION ||--o{ EXAM_SESSION_ANSWER : answers
    QUESTION ||--o{ EXAM_SESSION_QUESTION : ""
    QUESTION ||--o{ EXAM_SESSION_ANSWER : ""
    STUDENT { varchar id PK "FIN"
      varchar email UK
      varchar role
      int score
      varchar admitted_major
      varchar status
      boolean approved }
    STUDENT_CHOICES { varchar student_id FK
      int priority
      varchar choices }
    EXAM_SESSION { bigint id PK
      timestamp started_at
      timestamp ends_at
      varchar status
      int score }
    QUESTION { bigint id PK
      varchar subject
      varchar text
      varchar correct_answer }
    MAJOR { bigint id PK
      varchar name UK
      int quota }
    EXAM_CONFIG { bigint id PK
      int question_count
      int duration_minutes
      int passing_score }
    AUDIT_LOG { bigint id PK
      varchar student_id
      varchar action
      timestamp created_at }
```

---

## Getting Started

### Prerequisites
- Java 17+
- Maven 3.9+ (or the included Maven wrapper)
- PostgreSQL

### 1. Clone and create the database
```bash
git clone https://github.com/ilgarscode/edurank-api.git
cd edurank-api/edurank
createdb -U postgres edurank
```

### 2. Configure
Secrets are not stored in the repository. Copy the example file and fill in your values:
```bash
cp .env.example .env
```

| Variable | Required | Description |
|---|---|---|
| `DB_PASSWORD` | yes | PostgreSQL password |
| `JWT_SECRET` | yes | At least 32 characters, e.g. `openssl rand -base64 48` |
| `DB_URL` | no | Default `jdbc:postgresql://localhost:5432/edurank` |
| `DB_USERNAME` | no | Default `postgres` |
| `JWT_EXPIRATION_MINUTES` | no | Default `60` |
| `ADMIN_FIN`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` | no | Create the first admin on startup if no admin exists |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated origins for a browser frontend |
| `EXAM_SUBMIT_GRACE_SECONDS` | no | Late-submission tolerance, default `15` |

The `.env` file is read from the directory you start the application in (`edurank/`).
Real environment variables take precedence over it.

### 3. Run
```bash
mvn spring-boot:run
# or
mvn clean package && java -jar target/edurank-0.0.1-SNAPSHOT.jar
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`. Log in via `/api/auth/login`, then press **Authorize** and paste the token.

### 4. First admin
Set `ADMIN_FIN`, `ADMIN_EMAIL` and `ADMIN_PASSWORD` before the first start. The account is created
automatically when no admin exists yet. Further admins can be created with `POST /api/admin/create`.

### Upgrading a database created by the first version
Back up the database, then run the one-time script **before** starting the new version:
```bash
pg_dump -U postgres edurank > edurank-backup.sql
psql -U postgres -d edurank -f db/upgrade-existing-database.sql
```
The script:
- adds the priority column for major choices;
- detaches admin accounts from admission;
- resets placements made by the old algorithm.

Afterwards, check the major quotas, because the old version decreased them on every calculation.

---

## Typical Flow

1. **Admin:** create majors (`POST /api/majors`), questions (`POST /api/questions`) and settings (`PUT /api/exam-config`).
2. **Student:** register (`POST /api/students/register`) and log in (`POST /api/auth/login`).
3. **Student:** start the exam (`POST /api/exam/start`), then submit the answers (`POST /api/exam/submit/{sessionId}`) with
   ```json
   { "answers": { "12": "A", "15": "C" } }
   ```
4. **Student:** read the majors (`GET /api/majors`) and save choices in priority order (`POST /api/students/{fin}/choices`).
5. **Admin:** run the allocation (`POST /api/admission/calculate`), then approve or reject placements (`/api/admission/approve|reject/{fin}`).
6. **Student:** check the result (`GET /api/students/my-result`).

---

## API Overview

All endpoints except login, registration and Swagger require `Authorization: Bearer <token>`.
The full, interactive documentation is in Swagger UI.

| Area | Endpoints | Access |
|---|---|---|
| Auth | `POST /api/auth/login`, `POST /api/students/register` | Public |
| Exam | `POST /api/exam/start`, `POST /api/exam/submit/{id}` | Student |
| Exam views | `GET /api/exam/window/{id}`, `/review/{id}`, `/answers/{id}`, `/status/{id}`, `/history`, `/my-last-session` | Owner or admin |
| Student | `POST /api/students/{fin}/choices`, `GET /api/students/{fin}/result` | Owner or admin |
| Student | `GET /api/students/my-result`, `GET /api/students/ranking`, `GET /api/majors`, `GET /api/stats` | Student or admin |
| Users | `GET /api/students`, `GET /api/exam/history/{fin}` | Admin |
| Questions | `GET/POST /api/questions`, `PUT/DELETE /api/questions/{id}` | Admin |
| Majors | `POST /api/majors`, `PUT/DELETE /api/majors/{id}` | Admin |
| Exam config | `GET/PUT /api/exam-config` | Admin |
| Admission | `POST /api/admission/calculate`, `GET /pending`, `GET /results`, `POST /approve/{fin}`, `POST /reject/{fin}` | Admin |
| Admin | `POST /api/admin/create`, `GET /api/admin/exam-results[/{fin}]`, `GET /api/admin/logs[/{fin}]` | Admin |

### Error format
```json
{
  "timestamp": "2026-12-02T20:01:06.52",
  "status": 400,
  "error": "Bad Request",
  "message": "Göndərilən məlumatlar yanlışdır",
  "path": "/api/students/register",
  "fieldErrors": { "email": "Email formatı yanlışdır" }
}
```
User-facing messages are in Azerbaijani.

---

## Testing

```bash
cd edurank
mvn test
```
The tests use an in-memory H2 database, so no PostgreSQL is needed:
- **Unit tests:** the admission algorithm (ordering, passing score, fallback choices, ties, re-runs) and JWT handling.
- **Integration tests (MockMvc):** registration and validation, login, role rules, answer confidentiality, session ownership, scoring, retake protection, expiry, ranking privacy.

---

## Roadmap

- Docker Compose (API + PostgreSQL)
- Flyway migrations instead of `ddl-auto=update`
- Refresh tokens and login rate limiting
- Pagination for list endpoints
- Separate `User` entity and surrogate primary key instead of the FIN
