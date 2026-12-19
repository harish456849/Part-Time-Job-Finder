package com.parttimejobs.auth.config;

import com.parttimejobs.auth.model.AppUser;
import com.parttimejobs.auth.repository.UserRepository;
import com.parttimejobs.common.model.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the three demo accounts on a fresh auth database. The insertion order
 * (admin, poster, student) keeps ids 1/2/3 stable so job-service's demo seeder
 * can reference poster id 2 without a cross-service lookup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;

    public DataSeeder(UserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.seed-demo-data:true}") boolean enabled) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled) {
            return;
        }
        ensureUser("Platform Admin", "admin@parttime.local", "Admin@123", Role.ADMIN);
        ensureUser("Priya Patel (Demo Employer)", "poster@parttime.local", "Poster@123", Role.POSTER);
        ensureUser("Aarav Sharma (Demo Student)", "student@parttime.local", "Student@123", Role.USER);

        log.info("Seeded demo accounts:");
        log.info("  admin@parttime.local / Admin@123   (ADMIN)");
        log.info("  poster@parttime.local / Poster@123 (POSTER)");
        log.info("  student@parttime.local / Student@123 (USER)");
    }

    private AppUser ensureUser(String name, String email, String rawPassword, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            AppUser user = new AppUser();
            user.setName(name);
            user.setEmail(email.toLowerCase());
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setRole(role);
            user.setEnabled(true);
            return userRepository.save(user);
        });
    }
}
