package com.example.website.seeder;

import com.example.website.model.AccountStatus;
import com.example.website.model.Equipment;
import com.example.website.model.faculty;
import com.example.website.model.FacultyRequest;
import com.example.website.model.FacultyRequest.Status;
import com.example.website.model.User;
import com.example.website.repository.EquipmentRepository;
import com.example.website.repository.FacultyRepository;
import com.example.website.repository.FacultyRequestRepository;
import com.example.website.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        return args -> {
            createUser(userRepository, encoder, "student01", "Student123!", "STUDENT");
            createUser(userRepository, encoder, "faculty01", "  ", "FACULTY");
            createUser(userRepository, encoder, "admin01", "Admin123!", "ADMIN");

            // Sample sign-ups waiting for admin review
            createPendingUser(userRepository, encoder, "student02", "Student123!", "STUDENT");
            createPendingUser(userRepository, encoder, "faculty03", "Faculty123!", "FACULTY");

            System.out.println("--------------------------------");
            System.out.println("CAMPUS HUB DATA SEEDER COMPLETED");
            System.out.println("--------------------------------");
        };
    }

    // Accounts created before approval existed have no status. Mark them approved
    // so existing users (and the seeded admin) can still sign in.
    @Bean
    CommandLineRunner backfillAccountStatus(UserRepository userRepository) {
        return args -> {
            var legacy = userRepository.findByStatusIsNull();
            for (User u : legacy) {
                u.setStatus(AccountStatus.APPROVED);
                if (u.getCreatedAt() == null) {
                    u.setCreatedAt(LocalDateTime.now());
                }
            }
            if (!legacy.isEmpty()) {
                userRepository.saveAll(legacy);
                System.out.println("Approved " + legacy.size() + " existing account(s)");
            }
        };
    }

    // Profile details for faculty01
    @Bean
    CommandLineRunner seedFacultyProfiles(FacultyRepository repository) {
        return args -> {
            if (repository.findByUsername("faculty01").isEmpty()) {
                repository.save(new faculty(
                    "faculty01", "Dr. Maria Santos", "m.santos@campus.edu",
                    "Computer Science", "Associate Professor"));
                System.out.println("Created faculty profile: faculty01");
            }
        };
    }

    // Sample posts: three from faculty01 (one of each status) and one from another faculty member
    @Bean
    CommandLineRunner seedFacultyRequests(FacultyRequestRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }

            repository.save(post("faculty01", "Dr. Maria Santos", "m.santos@campus.edu", "Computer Science",
                "Upcoming event", "Science Fair 2026",
                "Annual science fair with student projects from all departments. Open to everyone.",
                LocalDate.now().plusDays(10), "Gymnasium", Status.PENDING));

            FacultyRequest approved = post("faculty01", "Dr. Maria Santos", "m.santos@campus.edu", "Computer Science",
                "Found item", "Black umbrella found in Room 204",
                "A black folding umbrella was left behind after the Tuesday lecture.",
                LocalDate.now().minusDays(2), "Security office, Main Building", Status.APPROVED);
            approved.setSubmittedAt(LocalDateTime.now().minusDays(2));
            approved.setReviewedAt(LocalDateTime.now().minusDays(1));
            approved.setReviewedBy("admin01");
            repository.save(approved);

            FacultyRequest rejected = post("faculty01", "Dr. Maria Santos", "m.santos@campus.edu", "Computer Science",
                "Upcoming event", "Faculty bake sale",
                "Bake sale to raise funds for the department outreach program.",
                LocalDate.now().plusDays(14), "Main lobby", Status.REJECTED);
            rejected.setSubmittedAt(LocalDateTime.now().minusDays(6));
            rejected.setReviewedAt(LocalDateTime.now().minusDays(5));
            rejected.setReviewedBy("admin01");
            rejected.setRejectionReason("Selling food on campus needs a permit. Please attach it and resubmit.");
            repository.save(rejected);

            repository.save(post("faculty02", "Prof. Jose Reyes", "j.reyes@campus.edu", "Engineering",
                "Found item", "Blue water bottle",
                "A blue insulated water bottle was found in the engineering lab.",
                LocalDate.now().minusDays(1), "Engineering department office", Status.PENDING));

            System.out.println("Created 4 sample posts");
        };
    }

    // Equipment students can check
    @Bean
    CommandLineRunner seedEquipment(EquipmentRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }

            repository.save(new Equipment("Projector", "Audio-visual", "Media Center", 5, 3, "Bring your own laptop cable."));
            repository.save(new Equipment("Portable speaker", "Audio-visual", "Media Center", 4, 0, null));
            repository.save(new Equipment("Wireless microphone", "Audio-visual", "Media Center", 6, 4, "Batteries included."));
            repository.save(new Equipment("Laptop", "IT", "IT Room 101", 10, 7, "Return by 5:00 PM the same day."));
            repository.save(new Equipment("HDMI adapter", "Accessories", "Library help desk", 12, 12, null));

            Equipment camera = new Equipment("Digital camera", "Media", "Media Center", 2, 1, "Lens cleaning in progress.");
            camera.setMaintenance(true);
            repository.save(camera);

            repository.save(new Equipment("Basketball", "Sports", "Gym equipment room", 8, 5, null));
            repository.save(new Equipment("Volleyball set", "Sports", "Gym equipment room", 3, 0, "Ball, net and posts."));

            System.out.println("Created sample equipment");
        };
    }

    // Approved posts so the student notice board has content
    @Bean
    CommandLineRunner seedBoardPosts(FacultyRequestRepository repository) {
        return args -> {
            seedApproved(repository, post("faculty01", "Dr. Maria Santos", "m.santos@campus.edu", "Computer Science",
                "Upcoming event", "Library Orientation Week",
                "Guided tours and research workshops for new students. No sign-up needed.",
                LocalDate.now().plusDays(3), "Main Library, 2nd floor", Status.APPROVED));

            seedApproved(repository, post("faculty02", "Prof. Jose Reyes", "j.reyes@campus.edu", "Engineering",
                "Upcoming event", "Intramurals Opening Ceremony",
                "Parade of teams followed by the opening games. Wear your department colors.",
                LocalDate.now().plusDays(8), "Gymnasium", Status.APPROVED));

            seedApproved(repository, post("faculty02", "Prof. Jose Reyes", "j.reyes@campus.edu", "Engineering",
                "Found item", "Student ID card",
                "A student ID card was found near the cafeteria. Come with another ID to claim it.",
                LocalDate.now().minusDays(1), "Registrar's office", Status.APPROVED));
        };
    }

    private void seedApproved(FacultyRequestRepository repository, FacultyRequest r) {
        if (repository.existsByTitle(r.getTitle())) {
            return;
        }
        r.setSubmittedAt(LocalDateTime.now().minusDays(1));
        r.setReviewedAt(LocalDateTime.now().minusHours(12));
        r.setReviewedBy("admin01");
        repository.save(r);
    }

    private FacultyRequest post(String username, String name, String email, String dept,
                                String type, String title, String details,
                                LocalDate date, String location, Status status) {
        FacultyRequest r = new FacultyRequest(name, email, dept, type, title, details);
        r.setSubmittedBy(username);
        r.setEventDate(date);
        r.setLocation(location);
        r.setStatus(status);
        return r;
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
        user.setStatus(AccountStatus.APPROVED);
        user.setCreatedAt(LocalDateTime.now());
        repository.save(user);

        System.out.println("Created: " + username + " [" + role + "]");
    }

    private void createPendingUser(
            UserRepository repository,
            BCryptPasswordEncoder encoder,
            String username,
            String password,
            String role) {

        if (repository.existsByUsername(username)) {
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setRole(role);
        user.setStatus(AccountStatus.PENDING);
        user.setCreatedAt(LocalDateTime.now().minusHours(3));
        repository.save(user);

        System.out.println("Created pending account: " + username + " [" + role + "]");
    }
}