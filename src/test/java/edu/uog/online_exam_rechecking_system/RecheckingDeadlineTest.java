package edu.uog.online_exam_rechecking_system;

import edu.uog.online_exam_rechecking_system.controller.DashboardController;
import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.ExamResultRepository;
import edu.uog.online_exam_rechecking_system.repository.RecheckingRequestRepository;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import edu.uog.online_exam_rechecking_system.service.RecheckingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecheckingDeadlineTest {

    private ExamResultRepository examResultRepository;
    private RecheckingRequestRepository recheckingRequestRepository;
    private UserRepository userRepository;
    private RecheckingService recheckingService;
    private DashboardController dashboardController;

    @BeforeEach
    void setUp() {
        examResultRepository = mock(ExamResultRepository.class);
        recheckingRequestRepository = mock(RecheckingRequestRepository.class);
        userRepository = mock(UserRepository.class);
        recheckingService = new RecheckingService(examResultRepository, recheckingRequestRepository, userRepository, mock(PasswordEncoder.class));
        dashboardController = new DashboardController(userRepository, examResultRepository, recheckingRequestRepository, recheckingService);
    }

    @Test
    void isWithinSevenDayDeadline_enforcesSevenDayWindow() {
        LocalDate today = LocalDate.now();

        assertTrue(recheckingService.isWithinSevenDayDeadline(today, today), "Day 0 should be allowed");
        assertTrue(recheckingService.isWithinSevenDayDeadline(today.minusDays(7), today), "Day 7 should be allowed");
        assertFalse(recheckingService.isWithinSevenDayDeadline(today.minusDays(8), today), "Day 8 should be expired");
        assertFalse(recheckingService.isWithinSevenDayDeadline(today.plusDays(1), today), "Future announcement should not be allowed");
        assertFalse(recheckingService.isWithinSevenDayDeadline(null, today), "Null announcement date should return false");
        assertFalse(recheckingService.isWithinSevenDayDeadline(today, null), "Null submission date should return false");
    }

    @Test
    @SuppressWarnings("unchecked")
    void studentDashboard_marksResultsOlderThanSevenDaysAsExpired() {
        User student = new User();
        student.setUserId(1);
        student.setUniversityId("25011598-001");
        student.setFullName("Test Student");

        LocalDate today = LocalDate.now();

        ExamResult withinDeadline = new ExamResult();
        withinDeadline.setResultId(10);
        withinDeadline.setStudent(student);
        withinDeadline.setAnnouncementDate(today.minusDays(7));

        ExamResult expiredResult = new ExamResult();
        expiredResult.setResultId(20);
        expiredResult.setStudent(student);
        expiredResult.setAnnouncementDate(today.minusDays(8));

        when(userRepository.findByUniversityId("25011598-001")).thenReturn(Optional.of(student));
        when(examResultRepository.findByStudentOrderByAnnouncementDateDesc(student))
                .thenReturn(List.of(withinDeadline, expiredResult));
        when(recheckingRequestRepository.findByStudentOrderBySubmissionDateDesc(student))
                .thenReturn(List.of());

        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("25011598-001");

        Model model = new ConcurrentModel();
        String view = dashboardController.studentDashboard(auth, model);

        assertEquals("student-dashboard", view);
        Set<Integer> expiredResultIds = (Set<Integer>) model.getAttribute("expiredResultIds");
        assertNotNull(expiredResultIds);
        assertFalse(expiredResultIds.contains(10), "Result announced 7 days ago should remain active");
        assertTrue(expiredResultIds.contains(20), "Result announced 8 days ago should be marked expired");
    }

    @Test
    void submitRequest_enforcesBr02AndReasonLengthValidation() {
        User student = new User();
        student.setUserId(1);
        student.setUniversityId("25011598-001");

        ExamResult result = new ExamResult();
        result.setResultId(10);
        result.setStudent(student);
        result.setSubjectCode("DS-201");
        result.setObtainedMarks(68);
        result.setTotalMarks(100);
        result.setAnnouncementDate(LocalDate.now());

        when(examResultRepository.findById(10)).thenReturn(Optional.of(result));

        // FR-12: Reason shorter than 10 characters rejected
        assertThrows(IllegalArgumentException.class, () ->
                recheckingService.submitRequest(10, student, "Too short", LocalDate.now()));

        // FR-13: Reason longer than 500 characters rejected
        String longReason = "A".repeat(501);
        assertThrows(IllegalArgumentException.class, () ->
                recheckingService.submitRequest(10, student, longReason, LocalDate.now()));

        // BR-02: Duplicate request for same subject rejected
        when(recheckingRequestRepository.existsByExamResult(result)).thenReturn(true);
        assertThrows(IllegalStateException.class, () ->
                recheckingService.submitRequest(10, student, "Valid rechecking reason for DS-201.", LocalDate.now()));
    }

    @Test
    void publishNewResult_enforcesFr08DuplicatePrevention() {
        User student = new User();
        student.setUserId(1);
        student.setUniversityId("25011598-001");

        when(userRepository.findById(1)).thenReturn(Optional.of(student));
        when(examResultRepository.existsByStudentAndSubjectCodeIgnoreCase(student, "DS-201")).thenReturn(true);

        assertThrows(IllegalStateException.class, () ->
                recheckingService.publishNewResult(1, "DS-201", "Software Engineering", 75, 100, LocalDate.now()));
    }
}
