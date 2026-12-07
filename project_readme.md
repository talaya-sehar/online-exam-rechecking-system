# Online Exam Re-checking System

A role-based full-stack web application built with **Spring Boot**, **Spring Security**, **Spring Data JPA**, **Thymeleaf**, and **Microsoft SQL Server** for managing university examination re-checking workflows.

---

## 1. Prerequisites & Dependencies

Ensure the following tools are installed on your system:
* **Java Development Kit (JDK):** Version 17 or higher (tested with Java 27)
* **Microsoft SQL Server:** Version 2019 or higher (with SQL Server Management Studio - SSMS)
* **Maven:** Included via the Maven Wrapper (`mvnw.cmd` on Windows / `./mvnw` on macOS/Linux)

### Installing Dependencies
Open a terminal inside the root project folder (`online-exam-rechecking-system`) and run:

```powershell
.\mvnw.cmd clean install -DskipTests
```

---

## 2. Database Initialization (SQL Server)

1. Open **SQL Server Management Studio (SSMS)** and connect to your local SQL Server instance (`localhost:1433`).
2. Open the included **`database_setup.sql`** file (located in the root of this ZIP archive).
3. Execute the entire script (`F5`). It will automatically:
   * Create the database `OnlineExamRecheckingDB`
   * Create the required tables (`users`, `results`, `rechecking_requests`)
   * Insert sample student/admin accounts, published exam results, and initial re-checking records.
4. Verify your database credentials in `src/main/resources/application.properties` match your local SQL Server setup:
   ```properties
   spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=OnlineExamRecheckingDB;encrypt=true;trustServerCertificate=true
   spring.datasource.username=sa
   spring.datasource.password=YourPasswordHere
   ```

---

## 3. Starting the Application

Run the Spring Boot server from the root project folder:

```powershell
.\mvnw.cmd spring-boot:run
```

Once started, access the application in your browser:
* **Login Portal:** `http://localhost:8080/login`
* **Swagger API Documentation (for testing):** `http://localhost:8080/swagger-ui/index.html`

---

## 4. Sample Test Accounts

| Role | University ID (Username) | Password | Full Name |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `admin123` | Controller of Examinations |
| **Student** | `25011598-001` | `student123` | Talaya Sehar |
| **Student** | `25011598-002` | `student123` | Rida Azmat |
| **Student** | `25011598-003` | `student123` | Hira Zafar |

*(Note: Passwords are stored using BCrypt hashing in the database.)*

---

## 5. Running Automated Tests

To execute the automated JUnit test suite validating the core business rules (**BR-01**: 7-day submission window, **BR-02**: one request per subject, and **FR-07/08/11/12/13** constraints):

```powershell
.\mvnw.cmd test
```