package edu.uog.online_exam_rechecking_system.controller;

import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.RecheckingRequest;
import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.ExamResultRepository;
import edu.uog.online_exam_rechecking_system.repository.RecheckingRequestRepository;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import edu.uog.online_exam_rechecking_system.service.RecheckingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final UserRepository userRepository;
    private final ExamResultRepository examResultRepository;
    private final RecheckingRequestRepository recheckingRequestRepository;
    private final RecheckingService recheckingService;

    public DashboardController(UserRepository userRepository,
                               ExamResultRepository examResultRepository,
                               RecheckingRequestRepository recheckingRequestRepository,
                               RecheckingService recheckingService) {
        this.userRepository = userRepository;
        this.examResultRepository = examResultRepository;
        this.recheckingRequestRepository = recheckingRequestRepository;
        this.recheckingService = recheckingService;
    }

    @GetMapping("/student/dashboard")
    public String studentDashboard(Authentication authentication, Model model) {
        User student = userRepository.findByUniversityId(authentication.getName()).orElseThrow();
        List<ExamResult> results = examResultRepository.findByStudentOrderByAnnouncementDateDesc(student);
        List<RecheckingRequest> requests = recheckingRequestRepository.findByStudentOrderBySubmissionDateDesc(student);

        Set<Integer> requestedResultIds = requests.stream()
                .map(r -> r.getExamResult().getResultId())
                .collect(Collectors.toSet());

        LocalDate today = LocalDate.now();
        Set<Integer> expiredResultIds = results.stream()
                .filter(r -> !recheckingService.isWithinSevenDayDeadline(r.getAnnouncementDate(), today))
                .map(ExamResult::getResultId)
                .collect(Collectors.toSet());

        model.addAttribute("user", student);
        model.addAttribute("results", results);
        model.addAttribute("requests", requests);
        model.addAttribute("requestedResultIds", requestedResultIds);
        model.addAttribute("expiredResultIds", expiredResultIds);
        return "student-dashboard";
    }

    @PostMapping("/student/submit-request")
    public String submitRecheckingRequest(@RequestParam("resultId") Integer resultId,
                                          @RequestParam("reason") String reason,
                                          Authentication authentication,
                                          RedirectAttributes redirectAttributes) {
        try {
            User student = userRepository.findByUniversityId(authentication.getName()).orElseThrow();
            recheckingService.submitRequest(resultId, student, reason, LocalDate.now());
            redirectAttributes.addFlashAttribute("successMessage", "Rechecking request submitted successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Authentication authentication, Model model) {
        User admin = userRepository.findByUniversityId(authentication.getName()).orElseThrow();
        List<RecheckingRequest> allRequests = recheckingRequestRepository.findAllByOrderBySubmissionDateDesc();
        List<User> students = userRepository.findByRoleOrderByUniversityIdAsc("STUDENT");
        List<ExamResult> allResults = examResultRepository.findAll();

        long pendingCount = allRequests.stream().filter(r -> "PENDING".equalsIgnoreCase(r.getStatus())).count();
        long approvedCount = allRequests.stream().filter(r -> "APPROVED".equalsIgnoreCase(r.getStatus())).count();
        long rejectedCount = allRequests.stream().filter(r -> "REJECTED".equalsIgnoreCase(r.getStatus())).count();

        model.addAttribute("user", admin);
        model.addAttribute("requests", allRequests);
        model.addAttribute("students", students);
        model.addAttribute("results", allResults);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("approvedCount", approvedCount);
        model.addAttribute("rejectedCount", rejectedCount);
        model.addAttribute("today", LocalDate.now());
        return "admin-dashboard";
    }

    // Separate Dashboard 1: Student Re-checking Requests
    @GetMapping("/admin/requests")
    public String adminRequestsDashboard(Authentication authentication, Model model) {
        User admin = userRepository.findByUniversityId(authentication.getName()).orElseThrow();
        List<RecheckingRequest> allRequests = recheckingRequestRepository.findAllByOrderBySubmissionDateDesc();

        model.addAttribute("user", admin);
        model.addAttribute("requests", allRequests);
        return "admin-requests";
    }

    // Separate Dashboard 2: Published Student Results
    @GetMapping("/admin/results")
    public String adminResultsDashboard(Authentication authentication, Model model) {
        User admin = userRepository.findByUniversityId(authentication.getName()).orElseThrow();
        List<ExamResult> allResults = examResultRepository.findAll();

        model.addAttribute("user", admin);
        model.addAttribute("results", allResults);
        return "admin-results";
    }

    @PostMapping("/admin/process-request")
    public String processRequest(@RequestParam("requestId") Integer requestId,
                                 @RequestParam("decision") String decision,
                                 @RequestParam(value = "revisedMarks", required = false) Integer revisedMarks,
                                 @RequestParam("adminComments") String adminComments,
                                 RedirectAttributes redirectAttributes) {
        try {
            recheckingService.processRequestDecision(requestId, decision, revisedMarks, adminComments);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Request #REQ-" + requestId + " has been marked as " + decision + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/requests";
    }

    @PostMapping("/admin/publish-result")
    public String publishResult(@RequestParam("studentId") Integer studentId,
                                @RequestParam("subjectCode") String subjectCode,
                                @RequestParam("subjectName") String subjectName,
                                @RequestParam("obtainedMarks") Integer obtainedMarks,
                                @RequestParam("totalMarks") Integer totalMarks,
                                @RequestParam("announcementDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate announcementDate,
                                RedirectAttributes redirectAttributes) {
        try {
            recheckingService.publishNewResult(studentId, subjectCode, subjectName, obtainedMarks, totalMarks, announcementDate);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Result for " + subjectCode.toUpperCase() + " published successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/update-result")
    public String updateResult(@RequestParam("resultId") Integer resultId,
                               @RequestParam("obtainedMarks") Integer obtainedMarks,
                               RedirectAttributes redirectAttributes) {
        try {
            recheckingService.updateResultMarks(resultId, obtainedMarks);
            redirectAttributes.addFlashAttribute("successMessage", "Examination marks updated successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/results";
    }

    @PostMapping("/admin/register-student")
    public String registerStudent(@RequestParam("universityId") String universityId,
                                  @RequestParam("fullName") String fullName,
                                  @RequestParam("department") String department,
                                  @RequestParam("password") String password,
                                  RedirectAttributes redirectAttributes) {
        try {
            User student = recheckingService.registerStudent(universityId, fullName, department, password);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Student " + student.getFullName() + " (" + student.getUniversityId() + ") registered successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/dashboard";
    }
}