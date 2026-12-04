package edu.uog.online_exam_rechecking_system.repository;

import edu.uog.online_exam_rechecking_system.model.ExamResult;
import edu.uog.online_exam_rechecking_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExamResultRepository extends JpaRepository<ExamResult, Integer> {
    List<ExamResult> findByStudentOrderByAnnouncementDateDesc(User student);
    boolean existsByStudentAndSubjectCodeIgnoreCase(User student, String subjectCode);
}