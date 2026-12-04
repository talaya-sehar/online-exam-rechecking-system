package edu.uog.online_exam_rechecking_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OnlineExamRecheckingSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(OnlineExamRecheckingSystemApplication.class, args);
	}
    
	@org.springframework.context.annotation.Bean
    org.springframework.boot.CommandLineRunner hashPlainTextPasswords(
            edu.uog.online_exam_rechecking_system.repository.UserRepository userRepository,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        return args -> userRepository.findAll().forEach(user -> {
            String pwd = user.getPassword();
            if (pwd != null && !pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$")) {
                user.setPassword(passwordEncoder.encode(pwd));
                userRepository.save(user);
            }
        });
    }
}
