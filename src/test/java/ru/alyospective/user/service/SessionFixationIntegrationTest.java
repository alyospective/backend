package ru.alyospective.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "spring.security.user.name=user",
            "spring.security.user.password=test-password"
        })
@ActiveProfiles("test")
@Testcontainers
class SessionFixationIntegrationTest {

    private static final Pattern CSRF_INPUT = Pattern.compile("<input[^>]*name=\"_csrf\"[^>]*>");
    private static final Pattern VALUE = Pattern.compile("value=\"([^\"]+)\"");

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @LocalServerPort int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void changesSessionIdOnRealLogin() throws Exception {
        HttpResponse<String> loginPage = send(request("/login").GET());
        assertThat(loginPage.statusCode()).isEqualTo(200);
        String before = sessionCookie(loginPage);

        String form =
                "username=user&password=test-password&_csrf="
                        + URLEncoder.encode(csrfToken(loginPage.body()), StandardCharsets.UTF_8);
        HttpResponse<String> login =
                send(
                        request("/login")
                                .header("Cookie", before)
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(HttpRequest.BodyPublishers.ofString(form)));

        assertThat(login.statusCode()).isEqualTo(302);
        assertThat(login.headers().firstValue("Location").orElseThrow()).doesNotContain("error");
        String after = sessionCookie(login);
        assertThat(after).isNotEqualTo(before);

        assertThat(send(request("/session-check").header("Cookie", after).GET()).statusCode())
                .isEqualTo(404);
        assertThat(send(request("/session-check").header("Cookie", before).GET()).statusCode())
                .isIn(302, 401);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request)
            throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String sessionCookie(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(value -> value.startsWith("SESSION="))
                .findFirst()
                .orElseThrow()
                .split(";", 2)[0];
    }

    private static String csrfToken(String html) {
        Matcher input = CSRF_INPUT.matcher(html);
        assertThat(input.find()).isTrue();
        Matcher value = VALUE.matcher(input.group());
        assertThat(value.find()).isTrue();
        return value.group(1);
    }
}
