package edu.uog.online_exam_rechecking_system.controller;

import edu.uog.online_exam_rechecking_system.model.RecheckingRequest;
import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import edu.uog.online_exam_rechecking_system.service.RecheckingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RecheckApiController {

    private final RecheckingService recheckingService;
    private final UserRepository userRepository;

    public RecheckApiController(RecheckingService recheckingService, UserRepository userRepository) {
        this.recheckingService = recheckingService;
        this.userRepository = userRepository;
    }

    // TC-03, TC-04, TC-05, TC-06: Student request submit karega
    @PostMapping("/student/recheck")
    public ResponseEntity<?> submitRequest(@RequestParam Integer resultId,
                                           @RequestParam String reason,
                                           Authentication auth) {
        try {
            User student = userRepository.findByUniversityId(auth.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Student not found"));
            RecheckingRequest saved = recheckingService.submitRequest(resultId, student, reason, LocalDate.now());
            return ResponseEntity.ok(Map.of(
                    "requestId", saved.getRequestId(),
                    "status", saved.getStatus(),
                    "message", "Request submitted successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // TC-07: Admin naya result publish karega
    @PostMapping("/admin/results")
    public ResponseEntity<?> publishResult(@RequestParam Integer studentUserId,
                                           @RequestParam String subjectCode,
                                           @RequestParam String subjectName,
                                           @RequestParam Integer obtainedMarks,
                                           @RequestParam(defaultValue = "100") Integer totalMarks) {
        try {
            recheckingService.publishNewResult(studentUserId, subjectCode, subjectName, obtainedMarks, totalMarks, LocalDate.now());
            return ResponseEntity.ok(Map.of("message", "Result published successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // TC-08 & TC-09: Admin request approve ya reject karega
    @PutMapping("/admin/requests/{requestId}")
    public ResponseEntity<?> processRequest(@PathVariable Integer requestId,
                                            @RequestParam String decision,
                                            @RequestParam(required = false) Integer revisedMarks,
                                            @RequestParam String comments) {
        try {
            recheckingService.processRequestDecision(requestId, decision, revisedMarks, comments);
            return ResponseEntity.ok(Map.of("status", decision, "comments", comments));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}