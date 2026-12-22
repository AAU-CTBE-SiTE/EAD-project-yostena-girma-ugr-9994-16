package com.mindcare.user.config;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.domain.User;
import com.mindcare.user.repository.UserRepository;
import com.mindcare.user.service.RoleCatalogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Component
@EnableConfigurationProperties(SeedProperties.class)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleCatalogService roleCatalogService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SeedProperties seedProperties;

    public DataSeeder(
            RoleCatalogService roleCatalogService,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SeedProperties seedProperties
    ) {
        this.roleCatalogService = roleCatalogService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedProperties = seedProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        roleCatalogService.ensureDefaultRoles();
        seedAdministrator();
    }

    private void seedAdministrator() {
        String password = seedProperties.getAdminPassword();
        if (password == null || password.isBlank()) {
            log.warn("ADMIN_PASSWORD is not set; default administrator account was not created");
            return;
        }
        String email = seedProperties.getAdminEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        Role adminRole = roleCatalogService.requireRole(RoleName.ADMINISTRATOR);
        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFirstName(seedProperties.getAdminFirstName());
        admin.setLastName(seedProperties.getAdminLastName());
        admin.setActive(true);
        admin.setRoles(new HashSet<>(Set.of(adminRole)));
        userRepository.save(admin);
        log.info("Seeded administrator account {}", email);
    }
}
