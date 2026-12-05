package ru.alyospective.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.alyospective.TestcontainersConfiguration;
import ru.alyospective.common.security.UserRole;
import ru.alyospective.user.event.SessionRevocationRequested;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, SessionIT.TestSessionController.class})
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class SessionIT {

    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(5);

    @LocalServerPort int port;

    @Autowired UserSessionService service;

    @Autowired FindByIndexNameSessionRepository<? extends Session> repository;

    @Autowired ApplicationEventPublisher events;

    @Autowired PlatformTransactionManager transactionManager;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build();

    @Test
    void sessionCookieHasRequiredFlags() throws Exception {
        String setCookie = sessionSetCookie(send(request("/test/session/csrf").GET()));

        assertThat(setCookie)
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Lax")
                .doesNotContain("Max-Age")
                .doesNotContain("Expires");
    }

    @Test
    void loginStrategyChangesSessionId() throws Exception {
        UUID userId = UUID.randomUUID();
        String before = cookieOf(send(request("/test/session/csrf").GET()));

        String after = cookieOf(send(loginRequest(userId).header("Cookie", before)));

        assertThat(after).isNotEqualTo(before);
        HttpResponse<String> me = me(after);
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).isEqualTo(userId.toString());
        assertThat(me(before).statusCode()).isEqualTo(401);
    }

    @Test
    void loginReplacesCsrfToken() throws Exception {
        HttpResponse<String> csrf = send(request("/test/session/csrf").GET());
        String oldToken = csrf.body();
        String cookie =
                cookieOf(send(loginRequest(UUID.randomUUID()).header("Cookie", cookieOf(csrf))));

        assertThat(postProtected(cookie, oldToken).statusCode()).isEqualTo(403);
        String newToken = send(request("/test/session/csrf").header("Cookie", cookie).GET()).body();
        assertThat(postProtected(cookie, newToken).statusCode()).isEqualTo(200);
    }

    @Test
    void adminPathRequiresAdminRole() throws Exception {
        String student = cookieOf(send(loginRequest(UUID.randomUUID())));
        String admin =
                cookieOf(
                        send(
                                request(
                                                "/test/session/login?role=ADMIN&userId="
                                                        + UUID.randomUUID())
                                        .POST(HttpRequest.BodyPublishers.noBody())));

        assertThat(
                        send(request("/api/v1/admin/probe").header("Cookie", student).GET())
                                .statusCode())
                .isEqualTo(403);
        assertThat(send(request("/api/v1/admin/probe").header("Cookie", admin).GET()).statusCode())
                .isEqualTo(200);
    }

    @Test
    void revokesAllConcurrentLoginsOfOneUserOnly() throws Exception {
        UUID userId = UUID.randomUUID();
        CompletableFuture<HttpResponse<String>> first = sendAsync(loginRequest(userId));
        CompletableFuture<HttpResponse<String>> second = sendAsync(loginRequest(userId));
        String firstCookie = cookieOf(first.get(10, TimeUnit.SECONDS));
        String secondCookie = cookieOf(second.get(10, TimeUnit.SECONDS));
        String foreignCookie = cookieOf(send(loginRequest(UUID.randomUUID())));
        assertThat(repository.findByPrincipalName(userId.toString())).hasSize(2);

        service.revokeAllSessions(userId);

        assertThat(me(firstCookie).statusCode()).isEqualTo(401);
        assertThat(me(secondCookie).statusCode()).isEqualTo(401);
        assertThat(me(foreignCookie).statusCode()).isEqualTo(200);
    }

    @Test
    void keepsOnlyCurrentSession() {
        UUID userId = UUID.randomUUID();
        String current = createSession(repository, userId);
        String other = createSession(repository, userId);

        service.revokeOtherSessions(userId, new MockHttpSession(null, current));

        assertThat(repository.findById(current)).isNotNull();
        assertThat(repository.findById(other)).isNull();
    }

    @Test
    void unknownCurrentSessionIdRevokesEverything() {
        UUID userId = UUID.randomUUID();
        createSession(repository, userId);
        createSession(repository, userId);

        service.revokeOtherSessions(userId, new MockHttpSession(null, "unknown"));

        assertThat(repository.findByPrincipalName(userId.toString())).isEmpty();
    }

    @Test
    void rejectsNullArgumentsWithoutDeletingSessions() {
        UUID userId = UUID.randomUUID();
        String sessionId = createSession(repository, userId);

        assertThatThrownBy(() -> service.revokeAllSessions(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(
                        () ->
                                service.revokeOtherSessions(
                                        null, new MockHttpSession(null, sessionId)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.revokeOtherSessions(userId, null))
                .isInstanceOf(NullPointerException.class);
        assertThat(repository.findById(sessionId)).isNotNull();
    }

    @Test
    void keepsCurrentSessionOfRealRequest() throws Exception {
        UUID userId = UUID.randomUUID();
        String current = cookieOf(send(loginRequest(userId)));
        String other = cookieOf(send(loginRequest(userId)));

        HttpResponse<String> response =
                send(
                        request("/test/session/revoke-others")
                                .header("Cookie", current)
                                .POST(HttpRequest.BodyPublishers.noBody()));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(me(current).statusCode()).isEqualTo(200);
        assertThat(me(other).statusCode()).isEqualTo(401);
    }

    @Test
    void revokesSessionsAfterCommit() {
        UUID userId = UUID.randomUUID();
        createSession(repository, userId);

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(
                        status -> {
                            events.publishEvent(
                                    new SessionRevocationRequested(
                                            UUID.randomUUID(), Instant.now(), userId));
                            assertThat(repository.findByPrincipalName(userId.toString()))
                                    .hasSize(1);
                        });

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(
                        () ->
                                assertThat(repository.findByPrincipalName(userId.toString()))
                                        .isEmpty());
    }

    @Test
    void keepsSessionsOnRollback() {
        UUID userId = UUID.randomUUID();
        createSession(repository, userId);

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(
                        status -> {
                            events.publishEvent(
                                    new SessionRevocationRequested(
                                            UUID.randomUUID(), Instant.now(), userId));
                            status.setRollbackOnly();
                        });

        assertThat(repository.findByPrincipalName(userId.toString())).hasSize(1);
    }

    @Test
    void rejectsExpiredSession() throws Exception {
        UUID userId = UUID.randomUUID();
        String cookie = cookieOf(send(loginRequest(userId)));
        String sessionId =
                repository.findByPrincipalName(userId.toString()).keySet().iterator().next();

        expire(repository, sessionId);

        assertThat(me(cookie).statusCode()).isEqualTo(401);
    }

    private static <S extends Session> String createSession(
            SessionRepository<S> repo, UUID userId) {
        var authentication =
                SessionAuthentication.of(new UserPrincipal(userId, "hash", UserRole.STUDENT, true));
        S session = repo.createSession();
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new org.springframework.security.core.context.SecurityContextImpl(authentication));
        repo.save(session);
        return session.getId();
    }

    private static <S extends Session> void expire(SessionRepository<S> repo, String sessionId) {
        S session = repo.findById(sessionId);
        assertThat(session).isNotNull();
        assertThat(session.getMaxInactiveInterval()).isEqualTo(Duration.ofDays(14));
        session.setLastAccessedTime(Instant.now().minus(Duration.ofDays(15)));
        repo.save(session);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(HTTP_TIMEOUT);
    }

    private HttpRequest.Builder loginRequest(UUID userId) {
        return request("/test/session/login?userId=" + userId)
                .POST(HttpRequest.BodyPublishers.noBody());
    }

    private HttpResponse<String> postProtected(String cookie, String token)
            throws IOException, InterruptedException {
        return send(
                request("/test/session/protected")
                        .header("Cookie", cookie)
                        .header("X-CSRF-TOKEN", token)
                        .POST(HttpRequest.BodyPublishers.noBody()));
    }

    private HttpResponse<String> me(String cookie) throws IOException, InterruptedException {
        return send(request("/test/session/me").header("Cookie", cookie).GET());
    }

    private HttpResponse<String> send(HttpRequest.Builder request)
            throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private CompletableFuture<HttpResponse<String>> sendAsync(HttpRequest.Builder request) {
        return client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString());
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
        SecurityFilterChain testSessionChain(
                HttpSecurity http,
                SecurityContextRepository securityContextRepository,
                CsrfTokenRepository csrfTokenRepository)
                throws Exception {
            return http.securityMatcher("/test/**")
                    .securityContext(
                            context -> context.securityContextRepository(securityContextRepository))
                    .csrf(
                            csrf ->
                                    csrf.csrfTokenRepository(csrfTokenRepository)
                                            .ignoringRequestMatchers(
                                                    "/test/session/login",
                                                    "/test/session/revoke-others"))
                    .authorizeHttpRequests(
                            auth ->
                                    auth.requestMatchers(
                                                    "/test/session/me",
                                                    "/test/session/revoke-others")
                                            .authenticated()
                                            .anyRequest()
                                            .permitAll())
                    .exceptionHandling(
                            errors ->
                                    errors.accessDeniedHandler(
                                                    (request, response, exception) ->
                                                            response.setStatus(
                                                                    HttpStatus.FORBIDDEN.value()))
                                            .authenticationEntryPoint(
                                                    new HttpStatusEntryPoint(
                                                            HttpStatus.UNAUTHORIZED)))
                    .build();
        }
    }

    @RestController
    static class TestSessionController {

        private final SessionAuthenticationStrategy strategy;

        private final UserSessionService service;
        private final SecurityContextRepository securityContextRepository;

        TestSessionController(
                SessionAuthenticationStrategy strategy,
                UserSessionService service,
                SecurityContextRepository securityContextRepository) {
            this.strategy = strategy;
            this.service = service;
            this.securityContextRepository = securityContextRepository;
        }

        @PostMapping("/test/session/revoke-others")
        String revokeOthers(Authentication authentication, HttpSession session) {
            service.revokeOtherSessions(UUID.fromString(authentication.getName()), session);
            return "ok";
        }

        @GetMapping("/test/session/csrf")
        String csrf(CsrfToken token) {
            return token.getToken();
        }

        @PostMapping("/test/session/login")
        String login(
                @RequestParam("userId") UUID userId,
                @RequestParam(name = "role", defaultValue = "STUDENT") UserRole role,
                HttpServletRequest request,
                HttpServletResponse response) {
            Authentication authentication =
                    SessionAuthentication.of(new UserPrincipal(userId, "hash", role, true));
            request.getSession();
            strategy.onAuthentication(authentication, request, response);
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            securityContextRepository.saveContext(context, request, response);
            return "ok";
        }

        @PostMapping("/test/session/protected")
        String protectedAction() {
            return "ok";
        }

        @GetMapping("/api/v1/admin/probe")
        String adminProbe() {
            return "ok";
        }

        @GetMapping("/test/session/me")
        String me(Authentication authentication) {
            return authentication.getName();
        }
    }
}
