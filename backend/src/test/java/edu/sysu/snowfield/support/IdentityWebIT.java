package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 真实服务器与真实 PostgreSQL 的注册、登录和当前用户 HTTP 契约。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class IdentityWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanUp() throws SQLException {
        execute("TRUNCATE TABLE user_role, app_user RESTART IDENTITY CASCADE");
    }

    @Test
    void registerNormalizesEmailHashesPasswordGrantsCustomerAndTokenReadsCurrentUser() throws Exception {
        ResponseEntity<String> registered = post("/api/v1/auth/register", Map.of(
                "email", "  New.User@Example.COM ",
                "password", "correct-horse-2026",
                "displayName", "  雪友小明  ",
                "phone", "+8613800000000"));

        assertThat(registered.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode body = JSON.readTree(registered.getBody());
        assertThat(body.get("success").asBoolean()).isTrue();
        assertThat(body.get("data").get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(body.get("data").get("accessToken").asText()).isNotBlank();
        assertThat(body.get("data").get("user").get("email").asText())
                .isEqualTo("new.user@example.com");
        assertThat(body.get("data").get("user").get("displayName").asText()).isEqualTo("雪友小明");
        assertThat(body.get("data").get("user").get("roles").get(0).asText()).isEqualTo("CUSTOMER");

        String storedHash = textScalar("SELECT password_hash FROM app_user WHERE email = 'new.user@example.com'");
        assertThat(storedHash).startsWith("$2").doesNotContain("correct-horse-2026");
        assertThat(passwordEncoder.matches("correct-horse-2026", storedHash)).isTrue();
        assertThat(scalar("SELECT count(*) FROM user_role ur JOIN role r ON r.role_id = ur.role_id "
                + "WHERE r.code = 'CUSTOMER'")).isEqualTo(1);

        ResponseEntity<String> me = client().get().uri("/api/v1/users/me")
                .header("Authorization", "Bearer " + body.get("data").get("accessToken").asText())
                .retrieve().toEntity(String.class);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(me.getBody()).get("data").get("email").asText())
                .isEqualTo("new.user@example.com");
    }

    @Test
    void duplicateEmailReturnsStableConflictWithoutSecondAccount() throws Exception {
        Map<String, String> request = Map.of(
                "email", "same@example.com", "password", "correct-horse-2026", "displayName", "雪友");
        post("/api/v1/auth/register", request);

        assertError(() -> post("/api/v1/auth/register", request),
                HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED");
        assertThat(scalar("SELECT count(*) FROM app_user WHERE email = 'same@example.com'"))
                .isEqualTo(1);
    }

    @Test
    void loginReturnsTokenWhileWrongPasswordAndDisabledAccountUseGenericError() throws Exception {
        post("/api/v1/auth/register", Map.of(
                "email", "login@example.com", "password", "correct-horse-2026", "displayName", "登录用户"));

        ResponseEntity<String> loggedIn = post("/api/v1/auth/login", Map.of(
                "email", "LOGIN@example.com", "password", "correct-horse-2026"));
        assertThat(loggedIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(loggedIn.getBody()).get("data").get("accessToken").asText()).isNotBlank();

        assertError(() -> post("/api/v1/auth/login", Map.of(
                        "email", "login@example.com", "password", "wrong-password")),
                HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        execute("UPDATE app_user SET status = 'DISABLED' WHERE email = 'login@example.com'");
        assertError(() -> post("/api/v1/auth/login", Map.of(
                        "email", "login@example.com", "password", "correct-horse-2026")),
                HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    }

    @Test
    void registrationRejectsPasswordBeyondBcryptUtf8Boundary() {
        assertError(() -> post("/api/v1/auth/register", Map.of(
                        "email", "long-password@example.com",
                        "password", "密码".repeat(30),
                        "displayName", "长密码用户")),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
    }

    private ResponseEntity<String> post(String path, Map<String, String> body) throws Exception {
        return client().post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .body(JSON.writeValueAsString(body)).retrieve().toEntity(String.class);
    }

    private RestClient client() {
        return RestClient.create("http://127.0.0.1:" + port);
    }

    private void assertError(ThrowingCall call, HttpStatus status, String code) {
        assertThatThrownBy(call::run)
                .isInstanceOf(HttpClientErrorException.class)
                .satisfies(thrown -> {
                    HttpClientErrorException ex = (HttpClientErrorException) thrown;
                    assertThat(ex.getStatusCode()).isEqualTo(status);
                    try {
                        JsonNode body = JSON.readTree(ex.getResponseBodyAsString());
                        assertThat(body.get("success").asBoolean()).isFalse();
                        assertThat(body.get("error").get("code").asText()).isEqualTo(code);
                        assertThat(ex.getResponseBodyAsString())
                                .doesNotContain("Exception", "java.", "org.springframework", "SQL");
                    } catch (Exception parseFailure) {
                        throw new AssertionError("错误响应不是合法契约 JSON", parseFailure);
                    }
                });
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private long scalar(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private String textScalar(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingCall {
        void run() throws Exception;
    }
}
