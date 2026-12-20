package com.navaneeth.multitenantgstplatform.infrastructure.seeder;

import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import com.navaneeth.multitenantgstplatform.feature.authentication.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class UserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.superadmin.email}")
    private String email;

    @Value("${app.superadmin.password}")
    private String password;

    @Override
    @Transactional
    public void run(String... args) {

        if (userRepository.existsByTenantIsNull()) {
            return;
        }

        if (!StringUtils.hasText(password)) {
            log.warn("No platform admin exists. Set SUPERADMIN_PASSWORD and restart to create one.");
            return;
        }

        userRepository.save(
                User.builder()
                        .name("Super Admin")
                        .email(email)
                        .username("superadmin")
                        .password(passwordEncoder.encode(password))
                        .build()
        );
    }
}
