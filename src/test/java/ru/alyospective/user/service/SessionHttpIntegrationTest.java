package ru.alyospective.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.alyospective.common.security.UserRole;

/** Проверка cookie и отзыва по HTTP. Эндпоинты /test/** существуют только в тестах. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(SessionHttpIntegrationTest.TestSessionController.class)
class SessionHttpIntegrationTest {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @LocalServerPort int port;

    @Autowired UserSessionService service;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void sessionCookieHasRequiredFlags() throws Exception {
        HttpResponse<String> response = send("GET", "/test/session/start", null);

        assertThat(sessionSetCookie(response))
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Lax");
    }

    @Test
    void changesSessionIdOnLogin() throws Exception {
        String before = cookieOf(send("GET", "/test/session/start", null));
        String after =
                cookieOf(send("POST", "/test/session/login?userId=" + UUID.randomUUID(), before));
        assertThat(after).isNotEqualTo(before);
        assertThat(send("GET", "/test/session/me", before).statusCode()).isEqualTo(401);
        assertThat(send("GET", "/test/session/me", after).statusCode()).isEqualTo(200);
    }

    @Test
    void rejectsOldCookieAfterRevocation() throws Exception {
        UUID userId = UUID.randomUUID();
        String cookie = cookieOf(send("POST", "/test/session/login?userId=" + userId, null));
        assertThat(send("GET", "/test/session/me", cookie).statusCode()).isEqualTo(200);
        service.revokeAllSessions(userId);
        assertThat(send("GET", "/test/session/me", cookie).statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> send(String method, String path, String cookie)
            throws IOException, InterruptedException {
        var request =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                        .method(method, HttpRequest.BodyPublishers.noBody());
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String sessionSetCookie(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(value -> value.startsWith("SESSION="))
                .findFirst()
                .orElseThrow();
    }

    private static String cookieOf(HttpResponse<String> response) {
        return sessionSetCookie(response).split(";", 2)[0];
    }

    @TestConfiguration
    static class TestSecurity {
        @Bean
        @Order(Ordered.HIGHEST_PRECEDENCE)
        SecurityFilterChain testSessionChain(HttpSecurity http) throws Exception {
            return http.securityMatcher("/test/**")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(
                            auth ->
                                    auth.requestMatchers("/test/session/me")
                                            .authenticated()
                                            .anyRequest()
                                            .permitAll())
                    .exceptionHandling(
                            errors ->
                                    errors.authenticationEntryPoint(
                                            new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                    .build();
        }
    }

    @RestController
    static class TestSessionController {
        private final SessionAuthenticationStrategy strategy;

        TestSessionController(SessionAuthenticationStrategy strategy) {
            this.strategy = strategy;
        }

        @GetMapping("/test/session/start")
        String start(HttpServletRequest request) {
            request.getSession().setAttribute("started", true);
            return "ok";
        }

        @PostMapping("/test/session/login")
        String login(
                @RequestParam("userId") UUID userId,
                HttpServletRequest request,
                HttpServletResponse response) {
            var principal = new UserPrincipal(userId, "hash", UserRole.STUDENT, true);
            Authentication authentication =
                    UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, principal.getAuthorities());
            request.getSession();
            strategy.onAuthentication(authentication, request, response);
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            new HttpSessionSecurityContextRepository().saveContext(context, request, response);
            return "ok";
        }

        @GetMapping("/test/session/me")
        String me(Authentication authentication) {
            return authentication.getName();
        }
    }
}
