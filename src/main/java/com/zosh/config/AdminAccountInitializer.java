
package com.zosh.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.zosh.enums.Role;
import com.zosh.model.User;
import com.zosh.repository.UserRepository;
import com.zosh.util.EmailNormalizer;

@Configuration
public class AdminAccountInitializer {

    @Bean
    public CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            String email = "admin@shopzosh.com";
            String password = "admin123";

            String normalizedEmail = EmailNormalizer.normalize(email);
            if (userRepository.findByEmail(normalizedEmail) != null) {
                return;
            }

            User admin = new User();
            admin.setFirstName("Admin");
            admin.setLastName("User");
            admin.setEmail(normalizedEmail);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole(Role.ROLE_ADMIN);

            userRepository.save(admin);
        };
    }
}
