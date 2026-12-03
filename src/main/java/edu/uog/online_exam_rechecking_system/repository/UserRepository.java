package edu.uog.online_exam_rechecking_system.repository;

import edu.uog.online_exam_rechecking_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUniversityId(String universityId);
    List<User> findByRoleOrderByUniversityIdAsc(String role);
}