package edu.uog.online_exam_rechecking_system.config;

import edu.uog.online_exam_rechecking_system.model.User;
import edu.uog.online_exam_rechecking_system.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String universityId) throws UsernameNotFoundException {
        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attr != null ? attr.getRequest() : null;
        String selectedRole = request != null ? request.getParameter("role") : null;

        User user = userRepository.findByUniversityId(universityId.trim())
                .orElseThrow(() -> {
                    if (request != null) {
                        request.getSession().setAttribute("LOGIN_ERROR", "University ID not found in records.");
                    }
                    return new UsernameNotFoundException("User not found: " + universityId);
                });

        // Verify selected dropdown role matches database role
        if (selectedRole != null && !user.getRole().equalsIgnoreCase(selectedRole)) {
            if (request != null) {
                request.getSession().setAttribute("LOGIN_ERROR", "Selected User Role does not match this account.");
            }
            throw new UsernameNotFoundException("Role mismatch for user: " + universityId);
        }

        if (request != null) {
            request.getSession().removeAttribute("LOGIN_ERROR");
        }

        return new org.springframework.security.core.userdetails.User(
                user.getUniversityId(),
                user.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
        );
    }
}
