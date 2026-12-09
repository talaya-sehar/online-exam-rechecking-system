-- ============================================================================
-- Online Exam Re-checking Request System (DS-201 Software Engineering)
-- Database Schema & Initialization Script (Microsoft SQL Server)
-- ============================================================================

-- 1. Create Database
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = 'OnlineExamRecheckingDB')
BEGIN
    CREATE DATABASE OnlineExamRecheckingDB;
END
GO

USE OnlineExamRecheckingDB;
GO

-- Drop tables in reverse foreign-key dependency order
DROP TABLE IF EXISTS rechecking_requests;
DROP TABLE IF EXISTS results;
DROP TABLE IF EXISTS users;
GO

-- 2. Users Table
CREATE TABLE users (
    user_id INT IDENTITY(1,1) PRIMARY KEY,
    university_id VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('STUDENT', 'ADMIN')),
    department VARCHAR(100) DEFAULT 'Software Engineering'
);
GO

-- 3. Results Table
CREATE TABLE results (
    result_id INT IDENTITY(1,1) PRIMARY KEY,
    student_id INT NOT NULL,
    subject_code VARCHAR(20) NOT NULL,
    subject_name VARCHAR(100) NOT NULL,
    obtained_marks INT NOT NULL,
    total_marks INT NOT NULL DEFAULT 100,
    announcement_date DATE NOT NULL,
    CONSTRAINT FK_Results_Users FOREIGN KEY (student_id) REFERENCES users(user_id)
);
GO

-- 4. Rechecking Requests Table
CREATE TABLE rechecking_requests (
    request_id INT IDENTITY(1,1) PRIMARY KEY,
    result_id INT NOT NULL UNIQUE, -- BR-02: One request per subject result
    student_id INT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    submission_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    original_marks INT NOT NULL,
    revised_marks INT NULL,
    admin_comments VARCHAR(500) NULL,
    decision_date DATE NULL,
    CONSTRAINT FK_Requests_Results FOREIGN KEY (result_id) REFERENCES results(result_id),
    CONSTRAINT FK_Requests_Users FOREIGN KEY (student_id) REFERENCES users(user_id)
);
GO

-- 5. Initial Test Accounts (BCrypt Hashed Passwords: 'admin123' / 'student123')
INSERT INTO users (university_id, full_name, password, role, department) VALUES
('admin', 'Controller of Examinations', '$2a$10$7kbtbq7MDKPPkrgzXF.fSuQ7uqURPLONEslWikWJ7...', 'ADMIN', 'Examination Office'),
('25011598-001', 'Talaya Sehar', '$2a$10$Hqv43n9JDugriBP/eUokfuHlxnvoW54c8qCkgE/QNXZ...', 'STUDENT', 'Data Science'),
('25011598-002', 'Rida Azmat', '$2a$10$ea6iN3FcyCCuPo1iPN1Qe.HmtvXVPXkdjP8788DNLv...', 'STUDENT', 'Data Science'),
('25011598-056', 'Khushma Batool', '$2a$10$NcSnUCJvEfz1ficXzzYpwODb33uFQoTr.o9f7eSMHnf...', 'STUDENT', 'Data Science'),
('25011598-003', 'Hira Zafar', '$2a$10$5ULPVrq/xYAHSGo1EHctF.pkeWyCaMVo/BDCU3IKA3...', 'STUDENT', 'Data Science');
GO

-- 6. Sample Published Results
INSERT INTO results (student_id, subject_code, subject_name, obtained_marks, total_marks, announcement_date) VALUES
(2, 'DS-201', 'Software Engineering', 68, 100, '2026-12-07'),
(2, 'CS-202', 'Data Structures & Algorithms', 72, 100, '2026-11-27'), -- Expired (> 7 days for BR-01 test)
(3, 'DS-201', 'Software Engineering', 70, 100, '2026-12-07'),
(4, 'DS-201', 'Software Engineering', 80, 100, '2026-12-07'),
(5, 'DS-201', 'Software Engineering', 70, 100, '2026-12-08'),
(2, 'GEDS-201', 'Islamic Studies', 89, 100, '2026-12-08'),
(2, 'GE 203', 'Pakistan Studies', 70, 100, '2026-12-08'),
(2, 'DS-203', 'Information Security', 79, 100, '2026-12-08'),
(2, 'STAT-201', 'Statistics', 85, 100, '2026-12-08');
GO

-- 7. Sample Re-checking Requests
INSERT INTO rechecking_requests (result_id, student_id, reason, submission_date, status, original_marks, revised_marks, admin_comments, decision_date) VALUES
(4, 4, 'Plz recheck my paper.', '2026-12-07', 'APPROVED', 69, 80, 'Rechecked', '2026-12-08'),
(1, 2, 'i want to increase my marks.', '2026-12-08', 'REJECTED', 68, 68, 'sorry , can''t', '2026-12-08'),
(6, 2, 'plz recheck my paper.', '2026-12-08', 'APPROVED', 69, 89, 'Good', '2026-12-08'),
(7, 2, 'I did a great job i think.', '2026-12-08', 'REJECTED', 70, 70, 'sorry', '2026-12-08'),
(8, 2, 'recheck my paper plz', '2026-12-08', 'PENDING', 79, NULL, NULL, NULL);
GO