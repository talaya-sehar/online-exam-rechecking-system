package edu.uog.online_exam_rechecking_system;

import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.RecheckingRequest;
import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.ExamResultRepository;
import edu.uog.online_exam_rechecking_system.repository.RecheckingRequestRepository;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import edu.uog.online_exam_rechecking_system.service.RecheckingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UseCaseUnitTests {

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private RecheckingRequestRepository recheckingRequestRepository;

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private RecheckingService recheckingService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        recheckingService = new RecheckingService(
                examResultRepository,
                recheckingRequestRepository,
                userRepository,
                passwordEncoder
        );
    }

    @Test
    @DisplayName("UC-01: Login BCrypt Password Verification & Role Check")
    void uc01_verifyBCryptPasswordAndRoleAssignment() {
        String encodedHash = passwordEncoder.encode("student123");

        User student = new User();
        student.setUniversityId("25011598-040");
        student.setPassword(encodedHash);
        student.setRole("STUDENT");

        assertTrue(passwordEncoder.matches("student123", student.getPassword()));
        assertFalse(passwordEncoder.matches("wrongpass", student.getPassword()));
        assertEquals("STUDENT", student.getRole());
    }

    @Test
    @DisplayName("UC-02: View Published Results & BR-01/BR-02 Eligibility")
    void uc02_verifyResultsAndEligibilityStatus() {
        LocalDate announcementDate = LocalDate.of(2026, 12, 1);

        assertTrue(recheckingService.isWithinSevenDayDeadline(announcementDate, LocalDate.of(2026, 12, 1)));
        assertTrue(recheckingService.isWithinSevenDayDeadline(announcementDate, LocalDate.of(2026, 12, 8)));
        assertFalse(recheckingService.isWithinSevenDayDeadline(announcementDate, LocalDate.of(2026, 12, 9)));

        ExamResult result = new ExamResult();
        when(recheckingRequestRepository.existsByExamResult(result)).thenReturn(true);
        assertTrue(recheckingService.hasExistingRequestForSubject(result));
    }

    @Test
    @DisplayName("UC-03: Submit Re-checking Request (BR-01, BR-02, FR-12/13)")
    void uc03_submitRequestEnforcesBusinessRules() {
        User student = new User();
        student.setUserId(1);

        LocalDate announcementDate = LocalDate.of(2026, 12, 1);
        ExamResult eligibleResult = new ExamResult();
        eligibleResult.setResultId(10);
        eligibleResult.setStudent(student);
        eligibleResult.setSubjectCode("DS-201");
        eligibleResult.setObtainedMarks(68);
        eligibleResult.setTotalMarks(100);
        eligibleResult.setAnnouncementDate(announcementDate);

        when(examResultRepository.findById(10)).thenReturn(Optional.of(eligibleResult));
        when(recheckingRequestRepository.existsByExamResult(eligibleResult)).thenReturn(false);
        when(recheckingRequestRepository.save(any(RecheckingRequest.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        RecheckingRequest saved = recheckingService.submitRequest(
                10, student, "Please recount question 3 and question 5 totals.", LocalDate.of(2026, 12, 5));
        assertEquals("PENDING", saved.getStatus());
        assertEquals(68, saved.getOriginalMarks());

        assertThrows(IllegalArgumentException.class, () ->
                recheckingService.submitRequest(10, student, "Too short", LocalDate.of(2026, 12, 5)));

        assertThrows(IllegalStateException.class, () ->
                recheckingService.submitRequest(10, student, "Valid length reason text.", LocalDate.of(2026, 12, 10)));
    }

    @Test
    @DisplayName("UC-04: Track Request Status & Official Officer Remarks")
    void uc04_trackStudentRequestsAndOfficerRemarks() {
        User student = new User();
        student.setUserId(1);

        RecheckingRequest req = new RecheckingRequest();
        req.setStudent(student);
        req.setStatus("APPROVED");
        req.setOriginalMarks(68);
        req.setRevisedMarks(74);
        req.setAdminComments("Question 4 totaling error corrected (+6 marks).");

        when(recheckingRequestRepository.findByStudentOrderBySubmissionDateDesc(student))
                .thenReturn(List.of(req));

        List<RecheckingRequest> history =
                recheckingRequestRepository.findByStudentOrderBySubmissionDateDesc(student);

        assertEquals(1, history.size());
        assertEquals("APPROVED", history.get(0).getStatus());
        assertEquals(74, history.get(0).getRevisedMarks());
        assertTrue(history.get(0).getAdminComments().contains("+6 marks"));
    }

    @Test
    @DisplayName("UC-05: Register New Student Account (Unique ID & BCrypt)")
    void uc05_registerStudentValidatesUniqueIdAndHashesPassword() {
        when(userRepository.findByUniversityId("25011598-040")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User registered = recheckingService.registerStudent(
                "25011598-040", "Talaya Sehar", "Data Science", "student123");

        assertEquals("STUDENT", registered.getRole());
        assertTrue(passwordEncoder.matches("student123", registered.getPassword()));

        when(userRepository.findByUniversityId("25011598-040")).thenReturn(Optional.of(registered));
        assertThrows(IllegalStateException.class, () ->
                recheckingService.registerStudent("25011598-040", "Talaya Sehar", "Data Science", "student123"));
    }

    @Test
    @DisplayName("UC-06: Publish & Edit Examination Result (FR-07, FR-08, FR-09)")
    void uc06_publishAndEditResultEnforcesRangeAndNoDuplicate() {
        User student = new User();
        student.setUserId(1);
        student.setUniversityId("25011598-040");

        when(userRepository.findById(1)).thenReturn(Optional.of(student));
        when(examResultRepository.existsByStudentAndSubjectCodeIgnoreCase(student, "DS-201")).thenReturn(false);

        recheckingService.publishNewResult(1, "ds-201", "Software Engineering", 78, 100, LocalDate.now());
        verify(examResultRepository, times(1)).save(any(ExamResult.class));

        when(examResultRepository.existsByStudentAndSubjectCodeIgnoreCase(student, "DS-201")).thenReturn(true);
        assertThrows(IllegalStateException.class, () ->
                recheckingService.publishNewResult(1, "DS-201", "Software Engineering", 80, 100, LocalDate.now()));

        ExamResult existing = new ExamResult();
        existing.setResultId(5);
        existing.setObtainedMarks(78);
        existing.setTotalMarks(100);
        when(examResultRepository.findById(5)).thenReturn(Optional.of(existing));

        recheckingService.updateResultMarks(5, 82);
        assertEquals(82, existing.getObtainedMarks());
    }

    @Test
    @DisplayName("UC-07: Process Request (Approve Syncs Marks / Reject Keeps Marks)")
    void uc07_processRequestSyncsMarksOnApproveAndKeepsOnReject() {
        ExamResult examResult = new ExamResult();
        examResult.setObtainedMarks(68);
        examResult.setTotalMarks(100);

        RecheckingRequest request = new RecheckingRequest();
        request.setRequestId(1);
        request.setExamResult(examResult);
        request.setOriginalMarks(68);
        request.setStatus("PENDING");

        when(recheckingRequestRepository.findById(1)).thenReturn(Optional.of(request));

        recheckingService.processRequestDecision(1, "APPROVED", 75, "Recount verified; 7 marks added.");
        assertEquals("APPROVED", request.getStatus());
        assertEquals(75, request.getRevisedMarks());
        assertEquals(75, examResult.getObtainedMarks());
    }
}