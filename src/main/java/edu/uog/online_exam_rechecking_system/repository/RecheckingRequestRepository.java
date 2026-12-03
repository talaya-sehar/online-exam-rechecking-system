package edu.uog.online_exam_rechecking_system.repository;

import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.RecheckingRequest;
import edu.uog.online_exam_rechecking_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecheckingRequestRepository extends JpaRepository<RecheckingRequest, Integer> {
    boolean existsByExamResult(ExamResult examResult);
    List<RecheckingRequest> findByStudentOrderBySubmissionDateDesc(User student);
    List<RecheckingRequest> findAllByOrderBySubmissionDateDesc();
}