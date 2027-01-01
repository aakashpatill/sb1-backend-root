package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Makes {@code skilledit.security.bootstrap.admin-email} an admin, so a fresh installation has someone who
 * can approve instructors: on startup if that user exists, otherwise when they register or sign in with Google.
 */
@Slf4j
@Component
public class AdminBootstrap implements ApplicationRunner {

    private final UserAccountRepository userAccountRepository;
    private final String adminEmail;

    public AdminBootstrap(UserAccountRepository userAccountRepository, IdentityProperties properties) {
        this.userAccountRepository = userAccountRepository;
        String configured = UserAccount.normalizeEmail(properties.getBootstrap().getAdminEmail());
        this.adminEmail = configured == null || configured.isEmpty() ? null : configured;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null) {
            return;
        }
        userAccountRepository.findByEmail(adminEmail).ifPresentOrElse(
                this::applyIfBootstrapAdmin,
                () -> log.info("Bootstrap admin {} is not registered yet; they become admin when they sign up", adminEmail));
    }

    /** Promotes {@code user} if it is the bootstrap admin. Returns whether it is. */
    public boolean applyIfBootstrapAdmin(UserAccount user) {
        if (adminEmail == null || !adminEmail.equals(user.getEmail())) {
            return false;
        }
        if (!user.isAdmin()) {
            log.warn("Granting ADMIN to bootstrap admin {}", adminEmail);
        }
        user.grantAdmin();
        return true;
    }
}
