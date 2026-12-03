package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 冬季商品、场次和缆车时段的匿名HTTP/PostgreSQL验证。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WinterCatalogWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private long campgroundId;

    @BeforeEach
    void setUp() throws SQLException {
        execute("TRUNCATE TABLE user_role, app_user, campground RESTART IDENTITY CASCADE");
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("""
                INSERT INTO ski_product (campground_id,code,name,product_kind,base_price,status) VALUES
                  (%d,'TICKET','滑雪日票','SKI_TICKET',188.00,'ACTIVE'),
                  (%d,'LESSON','双板课程','SKI_LESSON',388.00,'ACTIVE'),
                  (%d,'HIDDEN','停用票','SKI_TICKET',1.00,'INACTIVE')
                """.formatted(campgroundId, campgroundId, campgroundId));
        long ticketId = scalar("SELECT ski_product_id FROM ski_product WHERE code='TICKET'");
        long lessonId = scalar("SELECT ski_product_id FROM ski_product WHERE code='LESSON'");
        execute("""
                INSERT INTO ski_session
                  (ski_product_id,start_at,end_at,capacity,reserved_quantity,status) VALUES
                  (%d,'2027-12-20T09:00+08','2027-12-20T17:00+08',20,5,'OPEN'),
                  (%d,'2027-12-20T10:00+08','2027-12-20T12:00+08',10,10,'OPEN'),
                  (%d,'2027-12-21T10:00+08','2027-12-21T12:00+08',10,0,'CLOSED')
                """.formatted(ticketId, lessonId, lessonId));
        execute("INSERT INTO lift (campground_id,code,name) VALUES (%d,'L1','一号缆车')".formatted(campgroundId));
        long liftId = scalar("SELECT lift_id FROM lift WHERE code='L1'");
        execute("""
                INSERT INTO lift_slot
                  (lift_id,start_at,end_at,capacity,reserved_quantity,status,base_price) VALUES
                  (%d,'2027-12-20T09:00+08','2027-12-20T10:00+08',30,7,'OPEN',68.00),
                  (%d,'2027-12-20T10:00+08','2027-12-20T11:00+08',30,30,'OPEN',78.00),
                  (%d,'2027-12-21T09:00+08','2027-12-21T10:00+08',30,0,'CANCELLED',88.00)
                """.formatted(liftId, liftId, liftId));
    }

    @Test
    void anonymousProductAndSessionQueriesExposeOnlySellableCapacity() throws Exception {
        JsonNode products = data(get("/api/v1/ski/products?campgroundId=" + campgroundId));
        assertThat(products).hasSize(2);
        assertThat(products.get(0).get("basePrice").asText()).isEqualTo("188.00");

        JsonNode page = data(get("/api/v1/ski/sessions?campgroundId=" + campgroundId
                + "&productKind=SKI_TICKET&from=2027-12-19T16:00:00Z&to=2027-12-21T16:00:00Z"));
        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(page.get("content").get(0).get("remainingCapacity").asInt()).isEqualTo(15);
        assertThat(page.get("content").get(0).get("productKind").asText()).isEqualTo("SKI_TICKET");
    }

    @Test
    void anonymousLiftSlotQueryReturnsPriceAndRemainingCapacity() throws Exception {
        JsonNode page = data(get("/api/v1/lifts/slots?campgroundId=" + campgroundId
                + "&from=2027-12-19T16:00:00Z&to=2027-12-21T16:00:00Z"));
        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        JsonNode slot = page.get("content").get(0);
        assertThat(slot.get("remainingCapacity").asInt()).isEqualTo(23);
        assertThat(slot.get("basePrice").asText()).isEqualTo("68.00");
        assertThat(slot.get("currency").asText()).isEqualTo("CNY");
    }

    @Test
    void invalidKindAndTimeWindowReturnStableValidationErrors() {
        assertError(() -> get("/api/v1/ski/products?campgroundId=" + campgroundId + "&productKind=BAD"),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertError(() -> get("/api/v1/lifts/slots?campgroundId=" + campgroundId
                        + "&from=2027-12-21T00:00:00Z&to=2027-12-20T00:00:00Z"),
                HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
    }

    private ResponseEntity<String> get(String path) {
        return client().get().uri(path).retrieve().toEntity(String.class);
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
