package store.pickrr.identity.internal.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import store.pickrr.identity.internal.entity.User;
import store.pickrr.identity.internal.service.RoleService;
import store.pickrr.identity.internal.service.UserService;

import java.util.Locale;

/**
 * Creates the initial admin account on startup from {@code ADMIN_EMAIL} / {@code ADMIN_PASSWORD}.
 * Idempotent: an existing account is never recreated or overwritten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
public class AdminBootstrap implements ApplicationRunner {
    static final int MIN_PASSWORD_LENGTH = 8;

    private final AdminProperties properties;
    private final PasswordEncoder encoder;
    private final UserService userService;
    private final RoleService roleService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (isBlank(properties.email()) || isBlank(properties.password())) {
            log.warn("ADMIN_EMAIL / ADMIN_PASSWORD not set: no admin account will be created");
            return;
        }
        if (properties.password().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }

        String email = properties.email().trim().toLowerCase(Locale.ROOT);
        if (userService.existsByEmail(email)) {
            log.info("Admin account {} already exists", email);
            return;
        }

        User admin = User.register(email, encoder.encode(properties.password()), "Nguyen Van", "A", roleService.findByName("USER"));
        admin.grant(roleService.findByName("ADMIN"));
        userService.insert(admin);
        log.info("Created admin account {}", email);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
