package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.List;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 公共目录、真实可用性和可解释报价的匿名HTTP/PostgreSQL验证。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DiscoveryWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private long campgroundId;
    private long resourceTypeId;
    private long availableUnitId;
    private long maintenanceUnitId;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, season, resource_type, holiday, price_rule,
                               package_offer, lodging_reservation
                RESTART IDENTITY CASCADE
                """);
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("""
                INSERT INTO resource_type (campground_id,code,name,kind,base_capacity,base_price)
                VALUES (%d,'CABIN','木屋','CABIN',4,1280.00)
                """.formatted(campgroundId));
        resourceTypeId = scalar("SELECT resource_type_id FROM resource_type WHERE code='CABIN'");
        execute("INSERT INTO resource_type_stay_mode VALUES (%d,'OVERNIGHT')".formatted(resourceTypeId));
        execute("""
                INSERT INTO resource_unit (resource_type_id,code,name,capacity) VALUES
                  (%d,'A','可用木屋',4), (%d,'B','维修木屋',4)
                """.formatted(resourceTypeId, resourceTypeId));
        availableUnitId = scalar("SELECT resource_unit_id FROM resource_unit WHERE code='A'");
        maintenanceUnitId = scalar("SELECT resource_unit_id FROM resource_unit WHERE code='B'");
        execute("""
                INSERT INTO resource_open_rule
                  (resource_unit_id,valid_from,valid_to,weekday,open_time,close_time)
                SELECT resource_unit_id, DATE '2026-01-01', DATE '2028-12-31', weekday,
                       TIME '00:00', TIME '23:59'
                FROM resource_unit CROSS JOIN generate_series(1,7) weekday
                """);
        execute("""
                INSERT INTO resource_maintenance (resource_unit_id,period,status,reason)
                VALUES (%d,tstzrange('2027-12-20T00:00+08','2027-12-22T00:00+08','[)'),'OPEN','测试维修')
                """.formatted(maintenanceUnitId));
        execute("""
                INSERT INTO price_rule
                  (campground_id,resource_type_id,stay_mode,description,rule_type,operation,value,
                   priority,valid_from,valid_to)
                VALUES (%d,%d,'OVERNIGHT','旺季加价','SEASON','ADDITION',100.00,
                        10,DATE '2027-01-01',DATE '2027-12-31')
                """.formatted(campgroundId, resourceTypeId));
    }

    @Test
    void endedDayPassCannotBeSearchedOrQuoted() {
        var past = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).minusDays(2);
        String start = past + "T01:00:00Z", end = past + "T10:00:00Z";
        assertError(() -> get("/api/v1/availability/resources?campgroundId=" + campgroundId
                        + "&stayMode=DAY_PASS&guestCount=2&startAt=" + start + "&endAt=" + end),
                HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
        assertError(() -> post("/api/v1/quotes", Map.of("lodgingSelections", List.of(Map.of(
                        "resourceUnitId", Long.toString(availableUnitId), "guestCount", 2, "stayMode", "DAY_PASS",
                        "startAt", start, "endAt", end)))), HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
    }

    @Test
    void publicCatalogAndAvailabilityFilterMaintenanceAndActiveOccupancy() throws Exception {
        JsonNode campgrounds = data(get("/api/v1/campgrounds"));
        assertThat(campgrounds).hasSize(1);
        assertThat(campgrounds.get(0).get("id").asText()).isEqualTo(Long.toString(campgroundId));

        JsonNode types = data(get("/api/v1/resource-types?campgroundId=" + campgroundId));
        assertThat(types.get(0).get("stayModes").get(0).asText()).isEqualTo("OVERNIGHT");
        assertThat(data(get("/api/v1/resources/" + availableUnitId)).get("basePrice").asText())
                .isEqualTo("1280.00");

        JsonNode page = data(availability("CABIN"));
        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(page.get("content").get(0).get("id").asText())
                .isEqualTo(Long.toString(availableUnitId));
        assertThat(data(availability(null)).get("totalElements").asLong()).isEqualTo(1);

        createOccupancy();
        JsonNode occupied = data(availability("CABIN"));
        assertThat(occupied.get("totalElements").asLong()).isZero();
        assertThat(occupied.get("content")).isEmpty();
    }

    @Test
    void publicQuoteReturnsDailyExplanationAndRejectsUnavailableResource() throws Exception {
        JsonNode quote = data(post("/api/v1/quotes", quoteBody(availableUnitId, List.of())));
        assertThat(quote.get("currency").asText()).isEqualTo("CNY");
        assertThat(quote.get("totalAmount").asText()).isEqualTo("1380.00");
        assertThat(quote.get("items").get(0).get("dailyPrices").get(0).get("amount").asText())
                .isEqualTo("1380.00");
        assertThat(quote.get("items").get(0).get("dailyPrices").get(0).get("explanation").asText())
                .contains("旺季加价", "ADDITION");

        assertError(() -> post("/api/v1/quotes", quoteBody(maintenanceUnitId, List.of())),
                HttpStatus.UNPROCESSABLE_CONTENT, "RESOURCE_NOT_OPEN");
    }

    @Test
    void unknownSkiSessionFailsBeforeAnyWrite() {
        assertError(() -> post("/api/v1/quotes", quoteBody(availableUnitId,
                        List.of(Map.of("skiSessionId", "1", "quantity", 1)))),
                HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
    }

    private ResponseEntity<String> availability(String resourceKind) {
        return client().get().uri(builder -> {
                    var uri = builder.path("/api/v1/availability/resources")
                            .queryParam("campgroundId", campgroundId)
                            .queryParam("stayMode", "OVERNIGHT")
                            .queryParam("startAt", "2027-12-20T07:00:00Z")
                            .queryParam("endAt", "2027-12-21T04:00:00Z")
                            .queryParam("guestCount", 2);
                    if (resourceKind != null) {
                        uri.queryParam("resourceKind", resourceKind);
                    }
                    return uri.queryParam("page", 0).queryParam("size", 20).build();
                })
                .retrieve().toEntity(String.class);
    }

    private Map<String, Object> quoteBody(long unitId, List<?> skiSelections) {
        return Map.of(
                "lodgingSelections", List.of(Map.of(
                        "resourceUnitId", Long.toString(unitId),
                        "stayMode", "OVERNIGHT",
                        "startAt", "2027-12-20T15:00:00+08:00",
                        "endAt", "2027-12-21T12:00:00+08:00",
                        "guestCount", 2)),
                "packageSelections", List.of(), "skiSelections", skiSelections,
                "liftSelections", List.of(), "equipmentSelections", List.of());
    }

    private void createOccupancy() throws SQLException {
        execute("INSERT INTO app_user (email,password_hash,display_name) VALUES ('occupied@example.com','x','占用者')");
        long userId = scalar("SELECT user_id FROM app_user WHERE email='occupied@example.com'");
        execute("""
                INSERT INTO customer_order
                  (order_no,user_id,campground_id,status,total_amount,create_idempotency_key,create_request_fingerprint,expires_at)
                VALUES ('OCCUPIED',%d,%d,'PENDING_PAYMENT',1280.00,'occupied','fingerprint',now()+interval '15 minutes')
                """.formatted(userId, campgroundId));
        long orderId = scalar("SELECT order_id FROM customer_order WHERE order_no='OCCUPIED'");
        execute("""
                INSERT INTO order_item (order_id,item_type,item_name_snapshot,status,quantity,unit_price,subtotal)
                VALUES (%d,'LODGING','占用木屋','HELD',1,1280.00,1280.00)
                """.formatted(orderId));
        long itemId = scalar("SELECT order_item_id FROM order_item WHERE order_id=" + orderId);
        execute("""
                INSERT INTO lodging_reservation
                  (order_item_id,resource_unit_id,stay_mode,stay_period,guest_count,occupancy_status)
                VALUES (%d,%d,'OVERNIGHT',tstzrange('2027-12-20T15:00+08','2027-12-21T12:00+08','[)'),2,'HELD')
                """.formatted(itemId, availableUnitId));
    }

    private ResponseEntity<String> get(String path) {
        return client().get().uri(path).retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> post(String path, Map<String, Object> body) throws Exception {
        return client().post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .body(JSON.writeValueAsString(body)).retrieve().toEntity(String.class);
    }

    private JsonNode data(ResponseEntity<String> response) throws Exception {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return JSON.readTree(response.getBody()).get("data");
    }

    private void assertError(ThrowingCall call, HttpStatus status, String code) {
        assertThatThrownBy(call::run).isInstanceOf(HttpClientErrorException.class)
                .satisfies(thrown -> {
                    HttpClientErrorException ex = (HttpClientErrorException) thrown;
                    assertThat(ex.getStatusCode()).isEqualTo(status);
                    try {
                        assertThat(JSON.readTree(ex.getResponseBodyAsString()).get("error").get("code").asText())
                                .isEqualTo(code);
                    } catch (Exception parseFailure) {
                        throw new AssertionError("错误响应不是合法JSON", parseFailure);
                    }
                });
    }

    private RestClient client() {
        return RestClient.create("http://127.0.0.1:" + port);
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private long scalar(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingCall {
        void run() throws Exception;
    }
}
