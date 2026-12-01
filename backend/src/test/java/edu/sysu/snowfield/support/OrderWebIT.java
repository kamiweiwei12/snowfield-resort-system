package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import edu.sysu.snowfield.identity.application.AccessTokenPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 创建、分页查询、详情与取消订单的真实HTTP/PostgreSQL闭环。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class OrderWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private AccessTokenPort accessTokens;

    private long ownerId;
    private long otherId;
    private long adminId;
    private long resourceUnitId;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, season, resource_type, holiday, price_rule,
                               package_offer, lodging_reservation
                RESTART IDENTITY CASCADE
                """);
        execute("""
                INSERT INTO app_user (email, password_hash, display_name) VALUES
                  ('order-owner@example.com', 'x', '订单用户'),
                  ('order-other@example.com', 'x', '其他用户'),
                  ('order-admin@example.com', 'x', '管理员')
                """);
        ownerId = scalar("SELECT user_id FROM app_user WHERE email='order-owner@example.com'");
        otherId = scalar("SELECT user_id FROM app_user WHERE email='order-other@example.com'");
        adminId = scalar("SELECT user_id FROM app_user WHERE email='order-admin@example.com'");
        execute("INSERT INTO campground (code, name, timezone, currency) VALUES ('main', '雪野', 'Asia/Shanghai', 'CNY')");
        long campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("""
                INSERT INTO resource_type (campground_id, code, name, kind, base_capacity, base_price)
                VALUES (%d, 'CABIN', '木屋', 'CABIN', 4, 1280.00)
                """.formatted(campgroundId));
        long typeId = scalar("SELECT resource_type_id FROM resource_type WHERE code='CABIN'");
        execute("INSERT INTO resource_type_stay_mode (resource_type_id, stay_mode) VALUES (%d, 'OVERNIGHT')"
                .formatted(typeId));
        execute("INSERT INTO resource_unit (resource_type_id, code, name, capacity) VALUES (%d, 'ORDER-A', '订单测试屋', 4)"
                .formatted(typeId));
        resourceUnitId = scalar("SELECT resource_unit_id FROM resource_unit WHERE code='ORDER-A'");
        execute("""
                INSERT INTO resource_open_rule
                  (resource_unit_id, valid_from, valid_to, weekday, open_time, close_time)
                SELECT %d, DATE '2026-01-01', DATE '2028-12-31', weekday, TIME '00:00', TIME '23:59'
                FROM generate_series(1, 7) AS weekday
                """.formatted(resourceUnitId));
    }

    @Test
    void createReplayListAndDetailPreserveContactSnapshot() throws Exception {
        String token = token(ownerId, "CUSTOMER");
        ResponseEntity<String> created = create(token, "order-http-create", requestBody(List.of()));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode createdBody = JSON.readTree(created.getBody()).get("data");
        String orderId = createdBody.get("id").asText();
        assertThat(createdBody.get("contact").get("name").asText()).isEqualTo("预订联系人");
        assertThat(createdBody.get("remark").asText()).isEqualTo("靠近停车区");
        assertThat(createdBody.get("items")).hasSize(1);
        assertThat(createdBody.get("items").get(0).get("lodging").get("resourceUnitId").asText())
                .isEqualTo(Long.toString(resourceUnitId));

        ResponseEntity<String> replay = create(token, "order-http-create", requestBody(List.of()));
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(replay.getBody()).get("data").get("id").asText()).isEqualTo(orderId);
        assertThat(scalar("SELECT count(*) FROM customer_order")).isEqualTo(1);
        assertThat(textScalar("SELECT contact_name FROM customer_order WHERE order_id=" + orderId))
                .isEqualTo("预订联系人");

        JsonNode page = JSON.readTree(get("/api/v1/orders/me?page=0&size=20", token).getBody()).get("data");
        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(page.get("content").get(0).get("id").asText()).isEqualTo(orderId);
        JsonNode detail = JSON.readTree(get("/api/v1/orders/" + orderId, token).getBody()).get("data");
        assertThat(detail.get("orderNo").asText()).isEqualTo(createdBody.get("orderNo").asText());
    }

    @Test
    void ownerIsolationAndAdminCancelAreEnforced() throws Exception {
        String owner = token(ownerId, "CUSTOMER");
        String orderId = JSON.readTree(create(owner, "order-admin-cancel", requestBody(List.of())).getBody())
                .get("data").get("id").asText();

        assertError(() -> get("/api/v1/orders/" + orderId, token(otherId, "CUSTOMER")),
                HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND");
        assertThat(get("/api/v1/orders/" + orderId, token(adminId, "ADMIN")).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        ResponseEntity<String> cancelled = cancel(orderId, token(adminId, "ADMIN"), "admin-cancel-key");
        JsonNode data = JSON.readTree(cancelled.getBody()).get("data");
        assertThat(data.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(data.get("replayed").asBoolean()).isFalse();
        JsonNode replay = JSON.readTree(cancel(orderId, owner, "owner-replay-key").getBody()).get("data");
        assertThat(replay.get("replayed").asBoolean()).isTrue();
        assertThat(scalar("SELECT count(*) FROM lodging_reservation WHERE occupancy_status='RELEASED'"))
                .isEqualTo(1);
    }

    @Test
    void unsupportedMixedSelectionsFailBeforeOrderWrite() throws Exception {
        assertError(() -> create(token(ownerId, "CUSTOMER"), "unsupported-cart",
                        requestBody(List.of(Map.of("skiSessionId", "1", "quantity", 1)))),
                HttpStatus.UNPROCESSABLE_CONTENT, "PACKAGE_NOT_AVAILABLE");
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
    }

    private Map<String, Object> requestBody(List<?> skiSelections) {
        return Map.of(
                "expectedTotal", "1280.00",
                "contact", Map.of("name", " 预订联系人 ", "phone", "+8613800000099"),
                "remark", " 靠近停车区 ",
                "lodgingSelections", List.of(Map.of(
                        "resourceUnitId", Long.toString(resourceUnitId),
                        "stayMode", "OVERNIGHT",
                        "startAt", "2027-12-20T15:00:00+08:00",
                        "endAt", "2027-12-21T12:00:00+08:00",
                        "guestCount", 2)),
                "packageSelections", List.of(),
                "skiSelections", skiSelections,
                "liftSelections", List.of(),
                "equipmentSelections", List.of());
    }

    private ResponseEntity<String> create(String token, String key, Map<String, Object> body) throws Exception {
        return client().post().uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .body(JSON.writeValueAsString(body)).retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> cancel(String orderId, String token, String key) {
        return client().post().uri("/api/v1/orders/{id}/cancel", orderId)
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> get(String path, String token) {
        return client().get().uri(path).header("Authorization", "Bearer " + token)
                .retrieve().toEntity(String.class);
    }

    private RestClient client() {
        return RestClient.create("http://127.0.0.1:" + port);
    }

    private String token(long userId, String role) {
        return accessTokens.issue(userId, Set.of(role)).accessToken();
    }

    private void assertError(ThrowingCall call, HttpStatus status, String code) {
        assertThatThrownBy(call::run).isInstanceOf(HttpClientErrorException.class)
                .satisfies(thrown -> {
                    HttpClientErrorException ex = (HttpClientErrorException) thrown;
                    assertThat(ex.getStatusCode()).isEqualTo(status);
                    try {
                        JsonNode body = JSON.readTree(ex.getResponseBodyAsString());
                        assertThat(body.get("error").get("code").asText()).isEqualTo(code);
                    } catch (Exception parseFailure) {
                        throw new AssertionError("错误响应不是合法契约JSON", parseFailure);
                    }
                });
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private long scalar(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private String textScalar(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement();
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
