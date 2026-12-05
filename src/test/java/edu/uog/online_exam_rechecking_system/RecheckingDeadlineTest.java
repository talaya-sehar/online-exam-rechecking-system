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
}
