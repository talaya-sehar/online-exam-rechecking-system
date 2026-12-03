package edu.uog.online_exam_rechecking_system.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "rechecking_requests")
public class RecheckingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Integer requestId;

    @OneToOne
    @JoinColumn(name = "result_id", nullable = false, unique = true)
    private ExamResult examResult;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "submission_date", nullable = false)
    private LocalDate submissionDate;

    @Column(name = "status", nullable = false)
    private String status = "PENDING"; // PENDING, APPROVED, REJECTED

    @Column(name = "original_marks", nullable = false)
    private Integer originalMarks;

    @Column(name = "revised_marks")
    private Integer revisedMarks;

    @Column(name = "admin_comments", length = 500)
    private String adminComments;

    @Column(name = "decision_date")
    private LocalDate decisionDate;

    // Getters and Setters
    public Integer getRequestId() { return requestId; }
    public void setRequestId(Integer requestId) { this.requestId = requestId; }

    public ExamResult getExamResult() { return examResult; }
    public void setExamResult(ExamResult examResult) { this.examResult = examResult; }

    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDate getSubmissionDate() { return submissionDate; }
    public void setSubmissionDate(LocalDate submissionDate) { this.submissionDate = submissionDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getOriginalMarks() { return originalMarks; }
    public void setOriginalMarks(Integer originalMarks) { this.originalMarks = originalMarks; }

    public Integer getRevisedMarks() { return revisedMarks; }
    public void setRevisedMarks(Integer revisedMarks) { this.revisedMarks = revisedMarks; }

    public String getAdminComments() { return adminComments; }
    public void setAdminComments(String adminComments) { this.adminComments = adminComments; }

    public LocalDate getDecisionDate() { return decisionDate; }
    public void setDecisionDate(LocalDate decisionDate) { this.decisionDate = decisionDate; }
}