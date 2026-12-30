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
        seedAccount(
                seedProperties.getAdminEmail(),
                seedProperties.getAdminPassword(),
                seedProperties.getAdminFirstName(),
                seedProperties.getAdminLastName(),
                RoleName.ADMINISTRATOR,
                "ADMIN_PASSWORD"
        );
        seedAccount(
                seedProperties.getPatientEmail(),
                seedProperties.getPatientPassword(),
                seedProperties.getPatientFirstName(),
                seedProperties.getPatientLastName(),
                RoleName.PATIENT,
                "PATIENT_PASSWORD"
        );
        seedAccount(
                seedProperties.getReceptionistEmail(),
                seedProperties.getReceptionistPassword(),
                seedProperties.getReceptionistFirstName(),
                seedProperties.getReceptionistLastName(),
                RoleName.RECEPTIONIST,
                "RECEPTIONIST_PASSWORD"
        );
        seedAccount(
                seedProperties.getPsychiatristEmail(),
                seedProperties.getPsychiatristPassword(),
                seedProperties.getPsychiatristFirstName(),
                seedProperties.getPsychiatristLastName(),
                RoleName.PSYCHIATRIST,
                "PSYCHIATRIST_PASSWORD"
        );
    }

    private void seedAccount(
            String emailValue,
            String password,
            String firstName,
            String lastName,
            RoleName roleName,
            String passwordVariable
    ) {
        if (password == null || password.isBlank()) {
            log.warn("{} is not set; default {} account was not created", passwordVariable, roleName);
            return;
        }
        if (emailValue == null || emailValue.isBlank()) {
            log.warn("Email is not set; default {} account was not created", roleName);
            return;
        }
        String email = emailValue.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        Role role = roleCatalogService.requireRole(roleName);
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setActive(true);
        user.setRoles(new HashSet<>(Set.of(role)));
        userRepository.save(user);
        log.info("Seeded {} account {}", roleName, email);
    }
}
