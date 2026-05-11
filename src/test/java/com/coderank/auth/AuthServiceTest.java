package com.coderank.auth;

import com.coderank.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceTest {
    @Autowired
    private AuthService authService;

    @Autowired
    private AppUserRepository userRepository;

    @Test
    void registerCreatesUserAndReturnsToken() {
        AuthResponse response = authService.register(new AuthRequest("StudentOne", "StrongPass123"));

        assertThat(response.token()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(userRepository.existsByUsername("studentone")).isTrue();
    }
}
