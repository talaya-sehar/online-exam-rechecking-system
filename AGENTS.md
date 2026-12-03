# Online Exam Re-checking System (UOG)

Spring Boot 4.2.0 (Java 27) + Thymeleaf + Bootstrap 5 web application backed by Microsoft SQL Server (`OnlineExamRecheckingDB` on `localhost:1433`, `ddl-auto=validate`).

## Run & Test
- **Run locally:** `.\mvnw.cmd spring-boot:run` → `http://localhost:8080` (requires SQL Server running with schema already created).
- **Unit tests (no DB required):** `.\mvnw.cmd test -Dtest=RecheckingDeadlineTest`
- **Full test suite:** `.\mvnw.cmd test` (`OnlineExamRecheckingSystemApplicationTests` loads full Spring context and requires SQL Server).

## Architecture & Key Files
- **Entrypoint:** `src/main/java/edu/uog/online_exam_rechecking_system/OnlineExamRecheckingSystemApplication.java`
- **Config (`config/`):**
  - `SecurityConfig.java`: Form login (`/login`), role-based routes (`/admin/**` → `ROLE_ADMIN`, `/student/**` → `ROLE_STUDENT`), redirects on login by role, uses `NoOpPasswordEncoder` (plain-text demo passwords).
  - `CustomUserDetailsService.java`: Loads `User` by `universityId` and validates that the login form's `role` parameter matches `user.getRole()`.
- **Models (`model/`) & Repositories (`repository/`):**
  - `User` (`users` table) ↔ `UserRepository`: `userId`, `universityId` (unique), `fullName`, `password`, `role` (`STUDENT` | `ADMIN`), `department`.
  - `ExamResult` (`results` table) ↔ `ExamResultRepository`: `resultId`, `student` (`ManyToOne` → `User`), `subjectCode`, `subjectName`, `obtainedMarks`, `totalMarks`, `announcementDate`.
  - `RecheckingRequest` (`rechecking_requests` table) ↔ `RecheckingRequestRepository`: `requestId`, `examResult` (`OneToOne`, unique `result_id`), `student` (`ManyToOne` → `User`), `reason`, `submissionDate`, `status` (`PENDING` | `APPROVED` | `REJECTED`), `originalMarks`, `revisedMarks`, `adminComments`, `decisionDate`.
- **Service (`service/RecheckingService.java`):**
  - **BR-01 (7-day deadline):** `isWithinSevenDayDeadline(announcementDate, submissionDate)` allows `0 <= daysElapsed <= 7`.
  - **BR-02 (1 request per subject):** `hasExistingRequestForSubject(examResult)` checks `existsByExamResult`.
  - `submitRequest(...)`: Validates ownership, non-empty reason, BR-02, and BR-01; saves `PENDING` request.
  - `processRequestDecision(...)` (`@Transactional`): Admin `APPROVED` (updates `revisedMarks` and `examResult.obtainedMarks`) or `REJECTED` (keeps `originalMarks`), requiring `adminComments`.
  - `publishNewResult(...)`: Admin publishes a new `ExamResult` for a student.
- **Controller (`controller/`):**
  - `LoginController.java`: `GET /` redirects to `/login`; `GET /login` renders `login.html`.
  - `DashboardController.java`:
    - `GET /student/dashboard`: Loads student results, requests, `requestedResultIds`, and `expiredResultIds` (via `isWithinSevenDayDeadline(announcementDate, today)`) → `student-dashboard.html`.
    - `POST /student/submit-request`: Calls `recheckingService.submitRequest(...)`.
    - `GET /admin/dashboard`: Loads all requests, students, results, and status counts → `admin-dashboard.html`.
    - `POST /admin/process-request`: Calls `recheckingService.processRequestDecision(...)`.
    - `POST /admin/publish-result`: Calls `recheckingService.publishNewResult(...)`.
- **Views (`src/main/resources/templates/` & `static/`):**
  - `login.html`, `student-dashboard.html` (disables "Apply for Re-checking" button & omits modal when `expiredResultIds` contains `resultId`), `admin-dashboard.html`, `static/css/style.css`, `static/images/uog-banner.png`.
