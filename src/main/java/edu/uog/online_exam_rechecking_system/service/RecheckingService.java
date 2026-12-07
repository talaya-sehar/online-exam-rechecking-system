package edu.uog.online_exam_rechecking_system.service;

import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.RecheckingRequest;
import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.ExamResultRepository;
import edu.uog.online_exam_rechecking_system.repository.RecheckingRequestRepository;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class RecheckingService {

    private final ExamResultRepository examResultRepository;
    private final RecheckingRequestRepository recheckingRequestRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RecheckingService(ExamResultRepository examResultRepository,
                             RecheckingRequestRepository recheckingRequestRepository,
                             UserRepository userRepository,
                             PasswordEncoder passwordEncoder) {
        this.examResultRepository = examResultRepository;
        this.recheckingRequestRepository = recheckingRequestRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // BR-01: Seven-Day Submission Deadline (Day 0 to Day 7 allowed)
    public boolean isWithinSevenDayDeadline(LocalDate announcementDate, LocalDate submissionDate) {
        if (announcementDate == null || submissionDate == null) {
            return false;
        }
        long daysElapsed = ChronoUnit.DAYS.between(announcementDate, submissionDate);
        return daysElapsed >= 0 && daysElapsed <= 7;
    }

    // BR-02: One Request Per Subject
    public boolean hasExistingRequestForSubject(ExamResult examResult) {
        return recheckingRequestRepository.existsByExamResult(examResult);
    }

    // Student Workflow: Submit Rechecking Request applying FR-12, FR-13, BR-01, and BR-02
    public RecheckingRequest submitRequest(Integer resultId, User student, String reason, LocalDate submissionDate) {
        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new IllegalArgumentException("Selected subject result not found."));

        if (!result.getStudent().getUserId().equals(student.getUserId())) {
            throw new IllegalArgumentException("Unauthorized: This result does not belong to you.");
        }

        // FR-12 & FR-13: Reason must be between 10 and 500 characters
        String trimmedReason = (reason == null) ? "" : reason.trim();
        if (trimmedReason.length() < 10) {
            throw new IllegalArgumentException("FR-12 Violation: Written reason must be at least 10 characters long.");
        }
        if (trimmedReason.length() > 500) {
            throw new IllegalArgumentException("FR-13 Violation: Written reason cannot exceed 500 characters.");
        }

        // BR-02: One request per subject
        if (hasExistingRequestForSubject(result)) {
            throw new IllegalStateException("BR-02 Violation: You have already submitted a rechecking request for " + result.getSubjectCode() + ".");
        }

        // BR-01: Seven-day deadline
        if (!isWithinSevenDayDeadline(result.getAnnouncementDate(), submissionDate)) {
            long days = ChronoUnit.DAYS.between(result.getAnnouncementDate(), submissionDate);
            throw new IllegalStateException("BR-01 Violation: 7-day deadline has expired (" + days + " days have passed since result announcement).");
        }

        RecheckingRequest request = new RecheckingRequest();
        request.setExamResult(result);
        request.setStudent(student);
        request.setReason(trimmedReason);
        request.setSubmissionDate(submissionDate);
        request.setStatus("PENDING");
        request.setOriginalMarks(result.getObtainedMarks());

        return recheckingRequestRepository.save(request);
    }

    // Admin Workflow: Approve or Reject a Rechecking Request
    @Transactional
    public void processRequestDecision(Integer requestId, String decision, Integer revisedMarks, String adminComments) {
        RecheckingRequest request = recheckingRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Rechecking request not found."));

        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new IllegalStateException("This request has already been finalized (" + request.getStatus() + ").");
        }

        if (adminComments == null || adminComments.trim().isEmpty()) {
            throw new IllegalArgumentException("Official remarks are required before finalizing a decision.");
        }

        ExamResult examResult = request.getExamResult();

        if ("APPROVED".equalsIgnoreCase(decision)) {
            if (revisedMarks == null || revisedMarks < 0 || revisedMarks > examResult.getTotalMarks()) {
                throw new IllegalArgumentException("Revised marks must be between 0 and " + examResult.getTotalMarks() + ".");
            }
            request.setStatus("APPROVED");
            request.setRevisedMarks(revisedMarks);
            request.setAdminComments(adminComments.trim());

            examResult.setObtainedMarks(revisedMarks);
            examResultRepository.save(examResult);

        } else if ("REJECTED".equalsIgnoreCase(decision)) {
            request.setStatus("REJECTED");
            request.setRevisedMarks(request.getOriginalMarks());
            request.setAdminComments(adminComments.trim());
       } else {
            throw new IllegalArgumentException("Invalid decision action.");
        }

        request.setDecisionDate(LocalDate.now());
        recheckingRequestRepository.save(request);
    }

    // Admin Workflow: Publish New Examination Result (enforces FR-07 and FR-08)
    public void publishNewResult(Integer studentUserId, String subjectCode, String subjectName,
                                 Integer obtainedMarks, Integer totalMarks, LocalDate announcementDate) {
        User student = userRepository.findById(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Selected student not found."));

        String cleanCode = subjectCode.trim().toUpperCase();

        // FR-08: Reject duplicate result for same student and subject
        if (examResultRepository.existsByStudentAndSubjectCodeIgnoreCase(student, cleanCode)) {
            throw new IllegalStateException("FR-08 Violation: A result for " + cleanCode + " already exists for " + student.getUniversityId() + ".");
        }

        // FR-07: Reject marks outside 0 to 100
        if (obtainedMarks == null || obtainedMarks < 0 || obtainedMarks > totalMarks || totalMarks > 100) {
            throw new IllegalArgumentException("FR-07 Violation: Marks must be between 0 and " + totalMarks + " (max 100).");
        }

        ExamResult result = new ExamResult();
        result.setStudent(student);
        result.setSubjectCode(cleanCode);
        result.setSubjectName(subjectName.trim());
        result.setObtainedMarks(obtainedMarks);
        result.setTotalMarks(totalMarks);
        result.setAnnouncementDate(announcementDate != null ? announcementDate : LocalDate.now());

        examResultRepository.save(result);
    }

    // Admin Workflow: Update Marks of an Existing Result (FR-09)
    @Transactional
    public void updateResultMarks(Integer resultId, Integer updatedMarks) {
        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new IllegalArgumentException("Result record not found."));

        if (updatedMarks == null || updatedMarks < 0 || updatedMarks > result.getTotalMarks()) {
            throw new IllegalArgumentException("FR-07 Violation: Updated marks must be between 0 and " + result.getTotalMarks() + ".");
        }

        result.setObtainedMarks(updatedMarks);
        examResultRepository.save(result);
    }

    // Admin Workflow: Register a New Student Account
    public User registerStudent(String universityId, String fullName, String department, String rawPassword) {
        String cleanUniversityId = (universityId == null) ? "" : universityId.trim();
        String cleanFullName = (fullName == null) ? "" : fullName.trim();
        String cleanDepartment = (department == null) ? "" : department.trim();

        if (cleanUniversityId.isEmpty() || cleanFullName.isEmpty() || cleanDepartment.isEmpty()) {
            throw new IllegalArgumentException("University ID, full name, and department are required.");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("Initial password must be at least 6 characters long.");
        }
        if (userRepository.findByUniversityId(cleanUniversityId).isPresent()) {
            throw new IllegalStateException("A user with University ID " + cleanUniversityId + " already exists.");
        }

        User student = new User();
        student.setUniversityId(cleanUniversityId);
        student.setFullName(cleanFullName);
        student.setDepartment(cleanDepartment);
        student.setRole("STUDENT");
        student.setPassword(passwordEncoder.encode(rawPassword));

        return userRepository.save(student);
    }


}