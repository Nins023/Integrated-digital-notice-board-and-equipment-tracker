
package com.example.website.seeder;

import com.example.website.model.User;
import com.example.website.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        return args -> {

            createUser(
                userRepository,
                encoder,
                "student01",
                "Student123!",
                "STUDENT"
            );

            createUser(
                userRepository,
                encoder,
                "faculty01",
                "Faculty123!",
                "FACULTY"
            );

            createUser(
                userRepository,
                encoder,
                "admin01",
                "Admin123!",
                "ADMIN"
            );

            System.out.println("--------------------------------");
            System.out.println("CAMPUS HUB DATA SEEDER COMPLETED");
            System.out.println("--------------------------------");
        };
    }

    private void createUser(
            UserRepository repository,
            BCryptPasswordEncoder encoder,
            String username,
            String password,
            String role) {

        if (repository.existsByUsername(username)) {
            System.out.println("Already exists: " + username);
            return;
        }

        User user = new User();

        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setRole(role);

        repository.save(user);

        System.out.println("Created: " + username + " [" + role + "]");
    }
}
