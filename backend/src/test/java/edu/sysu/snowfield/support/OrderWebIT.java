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
    private long skiSessionId;
    private long liftSlotId;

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
        execute("INSERT INTO ski_product (campground_id, code, name, product_kind, base_price) VALUES (%d, 'HTTP-SKI', 'HTTP滑雪票', 'SKI_TICKET', 100.00)"
                .formatted(campgroundId));
        execute("""
                INSERT INTO ski_session (ski_product_id, start_at, end_at, capacity)
                SELECT ski_product_id, '2027-12-20T08:00+08', '2027-12-20T17:00+08', 10
                FROM ski_product WHERE code='HTTP-SKI'
                """);
        skiSessionId = scalar("SELECT ski_session_id FROM ski_session");
        execute("INSERT INTO lift (campground_id, code, name) VALUES (%d, 'HTTP-LIFT', 'HTTP缆车')"
                .formatted(campgroundId));
        execute("""
                INSERT INTO lift_slot (lift_id, start_at, end_at, capacity, base_price)
                SELECT lift_id, '2027-12-20T09:00+08', '2027-12-20T10:00+08', 10, 90.00
                FROM lift WHERE code='HTTP-LIFT'
                """);
        liftSlotId = scalar("SELECT lift_slot_id FROM lift_slot");
    }

    @Test
    void invalidContactPhoneDoesNotReserveRoomOrConsumeOrderKey() throws Exception {
        String customer = token(ownerId, "CUSTOMER");
        var body = new java.util.HashMap<>(requestBody(List.of()));
        String key = "contact-phone-retry";
        for (String invalid : List.of("abc@example.com", "   ", "123", "123456", "1234567890123456",
                "1380000ABCD", "123--4567", "123+4567")) {
            body.put("contact", Map.of("name", "预订联系人", "phone", invalid));
            assertError(() -> create(customer, key, body), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
        assertThat(scalar("SELECT count(*) FROM lodging_reservation")).isZero();

        body.put("contact", Map.of("name", "预订联系人", "phone", "+86 020-12345678"));
        assertThat(create(customer, key, body).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(scalar("SELECT count(*) FROM customer_order")).isOne();
        assertThat(scalar("SELECT count(*) FROM lodging_reservation")).isOne();
    }

    @Test
    void endedStayCannotBeOrdered() throws Exception {
        var body = new java.util.HashMap<>(requestBody(List.of()));
        var day = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).minusDays(3);
        body.put("lodgingSelections", List.of(Map.of(
                "resourceUnitId", Long.toString(resourceUnitId), "stayMode", "OVERNIGHT", "guestCount", 2,
                "startAt", day + "T15:00:00+08:00", "endAt", day.plusDays(1) + "T11:00:00+08:00")));
        assertError(() -> create(token(ownerId, "CUSTOMER"), "past-room", body),
                HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
        assertThat(scalar("SELECT count(*) FROM lodging_reservation")).isZero();
    }

    @Test
    void stayEndingBeforePaymentRollsBackAllConfirmationWrites() throws Exception {
        String customer = token(ownerId, "CUSTOMER");
        String id = JSON.readTree(create(customer, "ends-before-pay", requestBody(List.of())).getBody())
                .at("/data/id").asText();
        execute("UPDATE lodging_reservation SET stay_period=tstzrange(now()-interval '1 day',now(),'[)')");
        assertError(() -> payStay(id, customer), HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
        assertThat(scalar("SELECT count(*) FROM payment")).isZero();
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("PENDING_PAYMENT");
        assertThat(textScalar("SELECT occupancy_status FROM lodging_reservation")).isEqualTo("HELD");
        assertThat(scalar("SELECT count(*) FROM lodging_reservation_status_history WHERE to_status='CONFIRMED'"))
                .isZero();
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
    void mixedWinterSelectionsCreateRealItemsAndExposeRelations() throws Exception {
        Map<String, Object> body = new java.util.LinkedHashMap<>(requestBody(List.of(
                Map.of("skiSessionId", Long.toString(skiSessionId), "quantity", 2))));
        body.put("expectedTotal", "1570.00");
        body.put("liftSelections", List.of(
                Map.of("liftSlotId", Long.toString(liftSlotId), "quantity", 1)));

        JsonNode data = JSON.readTree(create(token(ownerId, "CUSTOMER"), "winter-cart", body).getBody())
                .get("data");

        assertThat(data.get("items")).hasSize(3);
        assertThat(data.get("items").toString()).contains("skiSessionId", Long.toString(skiSessionId));
        assertThat(data.get("items").toString()).contains("liftSlotId", Long.toString(liftSlotId));
        assertThat(scalar("SELECT reserved_quantity FROM ski_session WHERE ski_session_id=" + skiSessionId))
                .isEqualTo(2);
        assertThat(scalar("SELECT reserved_quantity FROM lift_slot WHERE lift_slot_id=" + liftSlotId))
                .isEqualTo(1);
    }

    private static final String ADMIN = "/api/v1/admin/";

    @Test
    void winterCheckoutPaysOnceAndIssuesOnlyAdmissionCodes() throws Exception {
        execute("""
                INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
                SELECT campground_id,'LESSON','Lesson','SKI_LESSON',200 FROM campground;
                INSERT INTO ski_session(ski_product_id,start_at,end_at,capacity)
                SELECT ski_product_id,'2027-12-20T10:00+08','2027-12-20T11:30+08',6
                FROM ski_product WHERE code='LESSON';
                INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                SELECT campground_id,'BOARD','Board','BULK',100,50 FROM campground;
                INSERT INTO equipment_stock(model_id,total_quantity,maintenance_quantity)
                SELECT model_id,8,0 FROM equipment_model
                """);
        String customer = token(ownerId, "CUSTOMER");
        var body = new java.util.LinkedHashMap<>(requestBody(List.of(
                Map.of("skiSessionId", Long.toString(skiSessionId), "quantity", 1),
                Map.of("skiSessionId", textScalar("SELECT max(ski_session_id) FROM ski_session"), "quantity", 1))));
        body.put("liftSelections", List.of(Map.of("liftSlotId", Long.toString(liftSlotId), "quantity", 1)));
        body.put("equipmentSelections", List.of(Map.of("equipmentModelId", textScalar("SELECT model_id FROM equipment_model"),
                "quantity", 1, "startAt", "2027-12-20T09:00:00+08:00", "endAt", "2027-12-20T17:00:00+08:00")));
        assertError(() -> create(customer, "winter-old", body), HttpStatus.CONFLICT, "PRICE_CHANGED");
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
        body.put("expectedTotal", "1820.00");
        JsonNode order = JSON.readTree(create(customer, "winter-all", body).getBody()).get("data");
        assertThat(order.get("items")).hasSize(5);
        String payment = client().post().uri("/api/v1/orders/" + order.get("id").asText() + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "winter-pay")
                .contentType(MediaType.APPLICATION_JSON).body("{\"desiredOutcome\":\"SUCCESS\"}")
                .retrieve().body(String.class);
        assertThat(JSON.readTree(payment).get("data").get("verificationCodes")).hasSize(3);
        assertThat(scalar("SELECT count(*) FROM payment WHERE status='SUCCEEDED' AND amount=1820")).isOne();
        cancel(order.get("id").asText(), customer, "winter-release");
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='VOID'")).isEqualTo(3);
        assertThat(scalar("SELECT count(*) FROM equipment_rental WHERE status='CANCELLED'")).isOne();
    }

    @Test
    void overviewSeparatesSessionCountsAndClipsRentalAtLocalMidnight() throws Exception {
        String customer = token(ownerId, "CUSTOMER");
        var body = new java.util.LinkedHashMap<>(requestBody(List.of(
                Map.of("skiSessionId", Long.toString(skiSessionId), "quantity", 2))));
        body.put("expectedTotal", "1570.00");
        body.put("liftSelections", List.of(Map.of("liftSlotId", Long.toString(liftSlotId), "quantity", 1)));
        String id = JSON.readTree(create(customer, "mixed-report", body).getBody()).get("data").get("id").asText();
        client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "mixed-payment")
                .contentType(MediaType.APPLICATION_JSON).body("{\"desiredOutcome\":\"SUCCESS\"}")
                .retrieve().toBodilessEntity();
        execute("""
                INSERT INTO verification_event(token_id,result,operator_id,idempotency_key,request_fingerprint)
                SELECT token_id,'ACCEPTED',%d,'accepted-' || token_id,'report'
                FROM verification_token JOIN order_item USING(order_item_id) WHERE item_type='SKI_TICKET';
                INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price)
                SELECT campground_id,'TEST','Board','BULK',0 FROM campground;
                INSERT INTO equipment_stock(model_id,total_quantity,maintenance_quantity)
                SELECT model_id,3,1 FROM equipment_model;
                INSERT INTO order_item(order_id,item_type,item_name_snapshot,quantity,unit_price,subtotal)
                SELECT order_id,'EQUIPMENT_RENTAL','Board',2,0,0 FROM customer_order;
                INSERT INTO equipment_rental(order_item_id,model_id,rental_period,quantity,status,picked_up_at,returned_at)
                SELECT order_item_id,model_id,tstzrange('2027-12-20T23:00+08','2027-12-21T02:00+08'),2,
                       'RETURNED','2027-12-20T23:00+08','2027-12-21T02:00+08'
                FROM order_item CROSS JOIN equipment_model WHERE item_type='EQUIPMENT_RENTAL'
                """.formatted(adminId));
        JsonNode days = JSON.readTree(get(ADMIN + "statistics/overview?start=2027-12-20&end=2027-12-21",
                token(adminId, "ADMIN")).getBody()).get("data");
        assertThat(days.get(0).get("skiBooked").asInt()).isEqualTo(2);
        assertThat(days.get(0).get("skiUsed").asInt()).isEqualTo(2);
        assertThat(days.get(0).get("liftBooked").asInt()).isOne();
        assertThat(days.get(0).get("liftUsed").asInt()).isZero();
        assertThat(days.get(0).get("capacitySeconds").asInt()).isEqualTo(172800);
        assertThat(days.get(0).get("rentalSeconds").asInt()).isEqualTo(7200);
        assertThat(days.get(1).get("rentalSeconds").asInt()).isEqualTo(14400);
    }

    @Test
    void overviewProtectsDatesAndCountsPaidOrdersOnce() throws Exception {
        String admin = token(adminId, "ADMIN");
        String customer = token(ownerId, "CUSTOMER");
        String url = ADMIN + "statistics/overview";
        assertError(() -> get(url, customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> get(url + "?start=2027-02-01&end=2027-01-01", admin),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertError(() -> get(url + "?start=2025-01-01&end=2027-01-01", admin),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(JSON.readTree(get(url, admin).getBody()).get("data")).hasSize(30);
        String id = JSON.readTree(create(customer, "reporting", requestBody(List.of())).getBody())
                .get("data").get("id").asText();
        client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "report-payment")
                .contentType(MediaType.APPLICATION_JSON).body("{\"desiredOutcome\":\"SUCCESS\"}")
                .retrieve().toBodilessEntity();
        String day = textScalar("SELECT (paid_at AT TIME ZONE 'Asia/Shanghai')::date FROM payment");
        String paid = url + "?start=" + day + "&end=" + day;
        assertThat(get(paid, admin).getBody()).contains("\"revenue\":\"1280.00\"");
        String window = url + "?start=2027-12-20&end=2027-12-21";
        JsonNode nights = JSON.readTree(get(window, admin).getBody()).get("data");
        assertThat(nights).hasSize(2);
        assertThat(nights.get(0).get("bookedNights").asInt()).isOne();
        assertThat(nights.get(1).get("bookedNights").asInt()).isZero();
        assertThat(nights.get(1).get("availableNights").asInt()).isOne();
        cancel(id, admin, "report-cancel");
        assertThat(get(paid, admin).getBody()).contains("\"revenue\":\"0.00\"");
        assertThat(get(window, admin).getBody()).doesNotContain("\"bookedNights\":1");
    }

    @Test
    void adminSearchCalendarAndStatusRespectOccupancy() throws Exception {
        String admin = token(adminId, "ADMIN");
        String customer = token(ownerId, "CUSTOMER");
        String unit = ADMIN + "resources/" + resourceUnitId;
        String calendar = unit + "/calendar?startAt=2027-12-19T16:00:00Z&endAt=2027-12-21T16:00:00Z";
        assertError(() -> get(ADMIN + "orders", customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> get(calendar, customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> get(ADMIN + "price-rules?campgroundId=1", customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> get(unit + "/calendar?startAt=2027-10-01T00:00Z&endAt=2027-12-01T00:00Z", admin),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(get(ADMIN + "resources?campgroundId=1&size=1", admin).getBody()).contains("ORDER-A");
        JsonNode order = JSON.readTree(create(customer, "managed", requestBody(List.of())).getBody()).get("data");
        String id = order.get("id").asText();
        String filter = ADMIN + "orders?status=PENDING_PAYMENT&orderNo=" + order.get("orderNo").asText();
        assertThat(get(filter, admin).getBody()).contains(order.get("orderNo").asText()).doesNotContain("contactPhone");
        assertThat(JSON.readTree(get(filter + "&page=1", admin).getBody()).get("data").get("content")).isEmpty();
        execute("""
                INSERT INTO resource_maintenance(resource_unit_id, period)
                VALUES (%d, tstzrange('2027-12-21T12:00+08', '2027-12-22T12:00+08', '[)'))
                """.formatted(resourceUnitId));
        assertThat(get(calendar, admin).getBody()).contains("HELD", "MAINTENANCE");
        String adjacent = unit + "/calendar?startAt=2027-12-21T04:00:00Z&endAt=2027-12-22T04:00:00Z";
        assertThat(get(adjacent, admin).getBody()).contains("MAINTENANCE").doesNotContain("HELD");
        assertError(() -> changeStatus(admin, "INACTIVE"), HttpStatus.CONFLICT, "BOOKING_CONFLICT");
        assertError(() -> changeStatus(admin, "MAINTENANCE"), HttpStatus.CONFLICT, "BOOKING_CONFLICT");
        cancel(id, admin, "release-admin");
        assertThat(get(calendar, admin).getBody()).doesNotContain("HELD", "RELEASED");
        changeStatus(admin, "MAINTENANCE");
        assertThat(textScalar("SELECT status FROM resource_unit")).isEqualTo("MAINTENANCE");
        assertError(() -> create(customer, "blocked", requestBody(List.of())), HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
        changeStatus(admin, "ACTIVE");
    }

    @Test
    void concurrentBookingAndDeactivationCannotBothSucceed() throws Exception {
        String admin = token(adminId, "ADMIN");
        String customer = token(ownerId, "CUSTOMER");
        var start = new java.util.concurrent.CyclicBarrier(2);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var booking = executor.submit(() -> {
                start.await(5, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    create(customer, "race-status", requestBody(List.of()));
                    return true;
                } catch (HttpClientErrorException.NotFound expected) {
                    return false;
                }
            });
            var close = executor.submit(() -> {
                start.await(5, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    changeStatus(admin, "INACTIVE");
                    return true;
                } catch (HttpClientErrorException.Conflict expected) {
                    return false;
                }
            });
            assertThat(booking.get()).isNotEqualTo(close.get());
            assertThat(scalar("SELECT count(*) FROM lodging_reservation")).isEqualTo(booking.get() ? 1 : 0);
            assertThat(textScalar("SELECT status FROM resource_unit")).isEqualTo(close.get() ? "INACTIVE" : "ACTIVE");
        }
    }

    private String desk(long item, String action, String actor) {
        return client().post().uri(ADMIN + "lodging/items/" + item + "/" + action)
                .header("Authorization", "Bearer " + actor).retrieve().body(String.class);
    }

    private void payStay(String id, String customer) {
        client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "stay-pay-" + id)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("desiredOutcome", "SUCCESS"))
                .retrieve().toBodilessEntity();
    }

    @Test
    void stayDeskChecksPaymentPeriodRoleFiltersAndConcurrentReplay() throws Exception {
        String admin = token(adminId, "ADMIN"), customer = token(ownerId, "CUSTOMER");
        String id = JSON.readTree(create(customer, "stay", requestBody(List.of())).getBody()).at("/data/id").asText();
        long item = scalar("SELECT order_item_id FROM lodging_reservation");
        assertError(() -> desk(item, "check-in", customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> desk(item, "check-in", admin), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        payStay(id, customer);
        assertError(() -> desk(item, "check-in", admin), HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE");
        assertError(() -> desk(item, "check-out", admin), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        String filters = ADMIN + "orders?stayFilter=";
        assertError(() -> get(filters + "INVALID", admin), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        execute("""
                UPDATE lodging_reservation SET stay_period = tstzrange(
                    date_trunc('day',now(),'Asia/Shanghai'),
                    date_trunc('day',now(),'Asia/Shanghai') + interval '1 day' - interval '1 microsecond')
                """);
        assertThat(JSON.readTree(get(filters + "ARRIVALS", admin).getBody()).at("/data/totalElements").asInt()).isOne();
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var start = new java.util.concurrent.CyclicBarrier(2);
            java.util.concurrent.Callable<String> arrive = () -> {
                start.await(5, java.util.concurrent.TimeUnit.SECONDS);
                return desk(item, "check-in", admin);
            };
            var first = executor.submit(arrive);
            var second = executor.submit(arrive);
            assertThat(first.get()).contains("IN_USE");
            assertThat(second.get()).contains("IN_USE");
        }
        assertThat(scalar("SELECT count(*) FROM lodging_reservation_status_history WHERE to_status='IN_USE'")).isOne();
        assertThat(JSON.readTree(get(filters + "ARRIVALS", admin).getBody()).at("/data/totalElements").asInt()).isZero();
        for (String filter : List.of("IN_HOUSE", "DEPARTURES")) {
            assertThat(JSON.readTree(get(filters + filter, admin).getBody()).at("/data/totalElements").asInt()).isOne();
            assertThat(JSON.readTree(get(filters + filter + "&page=1", admin).getBody()).at("/data/content")).isEmpty();
        }
        assertError(() -> cancel(id, customer, "deny-refund"), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(desk(item, "check-out", admin)).contains("RELEASED");
        assertThat(desk(item, "check-out", admin)).contains("RELEASED");
        assertThat(scalar("SELECT count(*) FROM lodging_reservation_status_history WHERE to_status='RELEASED'")).isOne();
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("COMPLETED");
        assertThat(textScalar("SELECT status FROM order_item")).isEqualTo("FULFILLED");
        assertThat(textScalar("SELECT status FROM payment")).isEqualTo("SUCCEEDED");
    }

    @Test
    void stayDeskRollsBackOnInconsistentOrderAndAllowsLateDeparture() throws Exception {
        String admin = token(adminId, "ADMIN"), customer = token(ownerId, "CUSTOMER");
        String id = JSON.readTree(create(customer, "late", requestBody(List.of())).getBody()).at("/data/id").asText();
        payStay(id, customer);
        long item = scalar("SELECT order_item_id FROM lodging_reservation");
        execute("UPDATE lodging_reservation SET stay_period=tstzrange(now()-interval '1 hour',now()+interval '1 day')");
        execute("UPDATE customer_order SET status='COMPLETED'");
        assertError(() -> desk(item, "check-in", admin), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(textScalar("SELECT occupancy_status FROM lodging_reservation")).isEqualTo("CONFIRMED");
        assertThat(scalar("SELECT count(*) FROM lodging_reservation_status_history WHERE to_status='IN_USE'")).isZero();
        execute("UPDATE customer_order SET status='CONFIRMED'");
        desk(item, "check-in", admin);
        execute("UPDATE lodging_reservation SET stay_period=tstzrange(now()-interval '2 days',now()-interval '1 hour')");
        assertThat(desk(item, "check-out", admin)).contains("RELEASED");
    }

    @Test
    void twoRoomsStayIndependentAndFiltersCountTheOrderOnce() throws Exception {
        String admin = token(adminId, "ADMIN"), customer = token(ownerId, "CUSTOMER");
        execute("""
                INSERT INTO resource_unit (resource_type_id, code, name, capacity)
                SELECT resource_type_id, 'ORDER-B', '第二间', capacity FROM resource_unit WHERE code='ORDER-A'
                """);
        long unit = scalar("SELECT resource_unit_id FROM resource_unit WHERE code='ORDER-B'");
        execute("""
                INSERT INTO resource_open_rule(resource_unit_id,valid_from,valid_to,weekday,open_time,close_time)
                SELECT %d,valid_from,valid_to,weekday,open_time,close_time FROM resource_open_rule
                """.formatted(unit));
        var body = new java.util.HashMap<>(requestBody(List.of()));
        var original = ((List<?>) body.get("lodgingSelections")).getFirst();
        body.put("lodgingSelections", List.of(original, Map.of("resourceUnitId", Long.toString(unit),
                "stayMode", "OVERNIGHT", "startAt", "2027-12-20T15:00:00+08:00",
                "endAt", "2027-12-21T12:00:00+08:00", "guestCount", 2)));
        body.put("expectedTotal", "2560.00");
        String id = JSON.readTree(create(customer, "rooms", body).getBody()).at("/data/id").asText();
        payStay(id, customer);
        execute("UPDATE lodging_reservation SET stay_period=tstzrange(now()-interval '1 hour',now()+interval '1 hour')");
        long one = scalar("SELECT min(order_item_id) FROM lodging_reservation");
        long two = scalar("SELECT max(order_item_id) FROM lodging_reservation");
        desk(one, "check-in", admin);
        desk(two, "check-in", admin);
        assertThat(JSON.readTree(get(ADMIN + "orders?stayFilter=IN_HOUSE", admin).getBody())
                .at("/data/totalElements").asInt()).isOne();
        desk(one, "check-out", admin);
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("IN_USE");
        desk(two, "check-out", admin);
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("COMPLETED");
    }

    private void changeStatus(String admin, String status) {
        client().patch().uri(ADMIN + "resources/" + resourceUnitId + "/status")
                .header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .body("{\"status\":\"" + status + "\"}").retrieve().toBodilessEntity();
    }

    @Test
    void publishedPricePreservesSnapshotAndRejectsTiedRules() throws Exception {
        String admin = token(adminId, "ADMIN");
        String customer = token(ownerId, "CUSTOMER");
        String id = JSON.readTree(create(customer, "old-price", requestBody(List.of())).getBody())
                .get("data").get("id").asText();
        client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "snapshot-payment")
                .contentType(MediaType.APPLICATION_JSON).body("{\"desiredOutcome\":\"SUCCESS\"}")
                .retrieve().toBodilessEntity();
        assertThat(get("/api/v1/orders/" + id, admin).getBody()).contains("CONFIRMED");
        String rule = """
                {"campgroundId":"1","stayMode":"OVERNIGHT","ruleType":"SPECIAL_DATE","operation":"FIXED",
                 "value":"1500.00","priority":20,"enabled":true,"validFrom":"2027-12-01","validTo":"2027-12-31",
                 "weekdays":[1],"dates":["2027-12-20"]}
                """;
        assertError(() -> publish(customer, rule), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> publish(admin, rule.replace("OVERNIGHT", "DAY_PASS")), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        String ruleId = JSON.readTree(publish(admin, rule)).get("data").get("id").asText();
        assertError(() -> publish(admin, rule), HttpStatus.CONFLICT, "PRICE_RULE_CONFLICT");
        assertThat(scalar("SELECT count(*) FROM price_rule")).isOne();
        assertThat(get(ADMIN + "price-rules?campgroundId=1", admin).getBody()).contains("1500.00", "2027-12-20");
        client().put().uri(ADMIN + "price-rules/" + ruleId).header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).body(rule.replace("1500", "1600")).retrieve().toBodilessEntity();
        assertThat(get("/api/v1/orders/" + id, admin).getBody()).contains("1280.00").doesNotContain("1600.00");
        cancel(id, admin, "release-price");
        var body = new java.util.LinkedHashMap<>(requestBody(List.of()));
        body.put("expectedTotal", "1600.00");
        assertThat(create(customer, "new-price", body).getBody()).contains("1600.00");
    }

    private void editPackage(String token, Map<String, Object> input) {
        client().put().uri(ADMIN + "packages/1").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).body(input).retrieve().toBodilessEntity();
    }

    @Test
    void packageAdministrationChecksScopeVersionAndHistory() throws Exception {
        var body = packageBody();
        String admin = token(adminId, "ADMIN"), customer = token(ownerId, "CUSTOMER");
        String path = ADMIN + "packages?campgroundId=1";
        assertError(() -> get(path, customer), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        var row = JSON.readTree(get(path, admin).getBody()).at("/data/content/0");
        assertThat(row.get("pricingValue").asText()).isEqualTo("0.10");
        var input = new java.util.HashMap<String, Object>();
        input.put("campgroundId", "1");
        input.put("pricingValue", "0.20");
        input.put("enabled", true);
        input.put("validFrom", "2027-12-20");
        input.put("validTo", "2027-12-21");
        input.put("updatedAt", row.get("updatedAt").asText());
        assertError(() -> editPackage(customer, input), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        input.put("campgroundId", "2");
        assertError(() -> editPackage(admin, input), HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
        input.put("campgroundId", "1");
        input.put("pricingValue", "1.01");
        assertError(() -> editPackage(admin, input), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        input.put("pricingValue", "0.20");
        input.put("validTo", "2027-12-19");
        assertError(() -> editPackage(admin, input), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        input.put("validTo", "2027-12-21");
        editPackage(admin, input);
        assertError(() -> editPackage(admin, input), HttpStatus.CONFLICT, "PRICE_CHANGED");
        var quote = client().post().uri("/api/v1/quotes").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        assertThat(JSON.readTree(quote).at("/data/totalAmount").asText()).isEqualTo("1274.00");
        body.put("contact", requestBody(List.of()).get("contact"));
        body.put("expectedTotal", "1422.00");
        assertError(() -> create(customer, "before-edit", body), HttpStatus.CONFLICT, "PRICE_CHANGED");
        body.put("expectedTotal", "1274.00");
        var order = JSON.readTree(create(customer, "after-edit", body).getBody()).get("data");
        input.put("updatedAt", JSON.readTree(get(path, admin).getBody()).at("/data/content/0/updatedAt").asText());
        input.put("enabled", false);
        input.put("pricingValue", "0.15");
        editPackage(admin, input);
        assertThat(JSON.readTree(get(path, admin).getBody()).at("/data/content/0/enabled").asBoolean()).isFalse();
        var publicList = client().get().uri("/api/v1/packages?campgroundId=1&arrivalDate=2027-12-20")
                .retrieve().body(String.class);
        assertThat(JSON.readTree(publicList).at("/data/content")).isEmpty();
        String id = order.get("id").asText();
        assertThat(JSON.readTree(get("/api/v1/orders/" + id, customer).getBody())
                .at("/data/packages/0/discountAmount").asText()).isEqualTo("296.00");
        cancel(id, customer, "cancel-after-edit");
        assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isZero();
    }

    @Test
    void oneRedeemedPackageTicketBlocksCustomerAndAdminRefunds() throws Exception {
        var body = packageBody();
        body.put("contact", requestBody(List.of()).get("contact"));
        body.put("expectedTotal", "1422.00");
        String customer = token(ownerId, "CUSTOMER");
        String admin = token(adminId, "ADMIN");
        String id = JSON.readTree(create(customer, "package-create", body).getBody()).at("/data/id").asText();
        String payment = client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "package-pay")
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("desiredOutcome", "SUCCESS"))
                .retrieve().body(String.class);
        execute("UPDATE verification_token SET valid_from=now()-interval '1 minute', valid_until=now()+interval '1 hour'");
        String skiItem = textScalar("SELECT order_item_id::text FROM order_item WHERE item_type='SKI_TICKET'");
        for (JsonNode code : JSON.readTree(payment).at("/data/verificationCodes")) {
            if (!skiItem.equals(code.get("orderItemId").asText())) continue;
            client().post().uri("/api/v1/verifications")
                    .header("Authorization", "Bearer " + admin).header("Idempotency-Key", "package-admit")
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("tokenCode", code.get("tokenCode").asText()))
                    .retrieve().toBodilessEntity();
            break;
        }
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='USED'")).isOne();
        assertError(() -> cancel(id, customer, "customer-refund"), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertError(() -> cancel(id, admin, "admin-refund"), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(scalar("SELECT count(*) FROM payment WHERE status='SUCCEEDED' AND amount=1422")).isOne();
        assertThat(scalar("SELECT count(*) FROM lodging_reservation WHERE occupancy_status='CONFIRMED'")).isOne();
        assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isEqualTo(2);
        assertThat(scalar("SELECT reserved_quantity FROM lift_slot")).isOne();
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='UNUSED'")).isEqualTo(2);
        long room = scalar("SELECT order_item_id FROM lodging_reservation");
        execute("UPDATE lodging_reservation SET stay_period=tstzrange(now()-interval '1 hour',now()+interval '1 day')");
        assertThat(desk(room, "check-in", admin)).contains("IN_USE");
        assertThat(desk(room, "check-out", admin)).contains("RELEASED");
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("IN_USE");
    }

    @Test
    void redeemedTicketStillAllowsPickupAndLastReturnCompletesMixedOrder() throws Exception {
        execute("""
                INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                SELECT campground_id,'BOARD','Board','BULK',100,50 FROM campground;
                INSERT INTO equipment_stock(model_id,total_quantity,maintenance_quantity)
                SELECT model_id,8,0 FROM equipment_model
                """);
        String customer = token(ownerId, "CUSTOMER");
        String admin = token(adminId, "ADMIN");
        var body = new java.util.LinkedHashMap<>(requestBody(List.of(
                Map.of("skiSessionId", Long.toString(skiSessionId), "quantity", 1))));
        body.put("lodgingSelections", List.of());
        body.put("equipmentSelections", List.of(Map.of("equipmentModelId", textScalar("SELECT model_id FROM equipment_model"),
                "quantity", 1, "startAt", "2027-12-20T09:00:00+08:00", "endAt", "2027-12-20T17:00:00+08:00")));
        body.put("expectedTotal", "250.00");
        String id = JSON.readTree(create(customer, "mixed-use", body).getBody()).at("/data/id").asText();
        String payment = client().post().uri("/api/v1/orders/" + id + "/payments/simulate")
                .header("Authorization", "Bearer " + customer).header("Idempotency-Key", "mixed-pay")
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("desiredOutcome", "SUCCESS"))
                .retrieve().body(String.class);
        execute("""
                UPDATE verification_token SET valid_from=now()-interval '1 minute', valid_until=now()+interval '1 hour';
                UPDATE equipment_rental SET rental_period=tstzrange(now()-interval '1 hour',now()+interval '1 hour','[)')
                """);
        String code = JSON.readTree(payment).at("/data/verificationCodes/0/tokenCode").asText();
        client().post().uri("/api/v1/verifications").header("Authorization", "Bearer " + admin)
                .header("Idempotency-Key", "admit").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("tokenCode", code)).retrieve().toBodilessEntity();
        String path = "/api/v1/orders/" + id;
        assertThat(JSON.readTree(get(path, customer).getBody()).at("/data/status").asText()).isEqualTo("IN_USE");
        assertThat(textScalar("SELECT status FROM order_item WHERE item_type='SKI_TICKET'")).isEqualTo("FULFILLED");
        String rental = ADMIN + "equipment/rentals/" + scalar("SELECT rental_id FROM equipment_rental");
        for (String action : List.of("pickup", "return")) {
            client().post().uri(rental + "/" + action).header("Authorization", "Bearer " + admin)
                    .header("Idempotency-Key", action).contentType(MediaType.APPLICATION_JSON)
                    .body("{}").retrieve().toBodilessEntity();
            assertThat(JSON.readTree(get(path, admin).getBody()).at("/data/status").asText())
                    .isEqualTo(action.equals("pickup") ? "IN_USE" : "COMPLETED");
        }
        assertThat(scalar("SELECT count(*) FROM order_status_history WHERE to_status='IN_USE'")).isOne();
        assertThat(scalar("SELECT count(*) FROM order_status_history WHERE to_status='COMPLETED'")).isOne();
        assertThat(scalar("SELECT count(*) FROM order_item WHERE status='FULFILLED'")).isEqualTo(2);
        assertThat(textScalar("SELECT status FROM payment")).isEqualTo("SUCCEEDED");
    }

    private Map<String, Object> packageBody() throws SQLException {
        execute("""
                INSERT INTO package_offer(campground_id,code,name,pricing_mode,pricing_value,valid_from,valid_to,stay_nights)
                VALUES (1,'SKI','双人住滑','DISCOUNT_RATE',0.10,'2027-12-20','2027-12-21',1);
                INSERT INTO package_component(package_offer_id,item_type,quantity,resource_type_id,ski_product_id)
                VALUES (1,'LODGING',1,1,NULL),(1,'SKI_TICKET',2,NULL,1)
                """);
        var room = Map.of("packageComponentId","1","itemType","LODGING","quantity",1,
                "resourceUnitId",Long.toString(resourceUnitId),"stayMode","OVERNIGHT","guestCount",2,
                "startAt","2027-12-20T15:00:00+08:00","endAt","2027-12-21T11:00:00+08:00");
        var ski = Map.of("packageComponentId","2","itemType","SKI_TICKET","quantity",2,
                "skiSessionId", Long.toString(skiSessionId));
        Map<String,Object> body = new java.util.HashMap<>();
        body.put("lodgingSelections", List.of());
        body.put("packageSelections", List.of(Map.of("packageOfferId","1","components",List.of(room,ski))));
        body.put("liftSelections",List.of(Map.of("liftSlotId",Long.toString(liftSlotId),"quantity",1)));
        return body;
    }

    @Test
    void mixedPackageRepricesAndPreservesHistory() throws Exception {
        var body = packageBody();
        String owner = token(ownerId,"CUSTOMER");
        var catalog = client().get().uri("/api/v1/packages?campgroundId=1&arrivalDate=2027-12-20")
                .retrieve().body(String.class);
        assertThat(JSON.readTree(catalog).at("/data/content/0/components")).hasSize(2);
        var quote = client().post().uri("/api/v1/quotes").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        assertThat(JSON.readTree(quote).at("/data/totalAmount").asText()).isEqualTo("1422.00");
        assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isZero();
        body.put("contact", requestBody(List.of()).get("contact"));
        body.put("expectedTotal","1.00");
        assertError(() -> create(owner,"stale",body), HttpStatus.CONFLICT,"PRICE_CHANGED");
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
        body.put("expectedTotal","1422.00");
        var order = JSON.readTree(create(owner,"mixed",body).getBody()).get("data");
        assertThat(order.at("/packages/0/discountAmount").asText()).isEqualTo("148.00");
        assertThat(order.at("/items/0/priceExplanation/packageDiscount").asText()).isEqualTo("128.00");
        assertThat(scalar("SELECT count(*) FROM order_item WHERE order_package_id IS NOT NULL")).isEqualTo(2);
        execute("UPDATE package_offer SET enabled=false,name='changed'");
        assertThat(create(owner,"mixed",body).getBody()).contains("双人住滑");
        assertError(() -> create(owner,"disabled",body), HttpStatus.UNPROCESSABLE_CONTENT,"PACKAGE_NOT_AVAILABLE");
        cancel(order.get("id").asText(),owner,"cancel-package");
        assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isZero();
        assertThat(scalar("SELECT reserved_quantity FROM lift_slot")).isZero();
    }

    @Test
    void wrongDurationCannotClaimPackage() throws Exception {
        var body = packageBody();
        execute("UPDATE package_offer SET stay_nights=2");
        body.put("contact",requestBody(List.of()).get("contact"));
        body.put("expectedTotal","1422.00");
        assertError(() -> create(token(ownerId,"CUSTOMER"),"wrong",body),
                HttpStatus.UNPROCESSABLE_CONTENT,"PACKAGE_NOT_AVAILABLE");
        assertThat(scalar("SELECT count(*) FROM order_package")).isZero();
        assertThatThrownBy(() -> execute("UPDATE package_offer SET stay_nights=0")).isInstanceOf(SQLException.class);
    }

    @Test
    void equipmentDepositStaysFullAndInsufficientStockRollsBack() throws Exception {
        var body = packageBody();
        execute("""
                INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                VALUES(1,'DUO','雪具','BULK',100,50);
                INSERT INTO equipment_stock(model_id,total_quantity) VALUES(1,1);
                INSERT INTO package_component(package_offer_id,item_type,quantity,equipment_model_id)
                VALUES(1,'EQUIPMENT_RENTAL',2,1)
                """);
        var bundle = JSON.valueToTree(body).at("/packageSelections/0");
        var components = (tools.jackson.databind.node.ArrayNode) bundle.get("components");
        components.addObject().put("packageComponentId","3").put("itemType","EQUIPMENT_RENTAL")
                .put("quantity",2).put("equipmentModelId","1")
                .put("startAt","2027-12-20T08:00:00+08:00").put("endAt","2027-12-20T17:00:00+08:00");
        body.put("packageSelections",List.of(bundle));
        body.put("expectedTotal","1702.00");
        body.put("contact",requestBody(List.of()).get("contact"));
        String owner = token(ownerId,"CUSTOMER");
        assertError(() -> create(owner,"no-stock",body),HttpStatus.CONFLICT,"INVENTORY_INSUFFICIENT");
        assertThat(scalar("SELECT count(*) FROM customer_order")).isZero();
        execute("UPDATE equipment_stock SET total_quantity=2");
        var order = JSON.readTree(create(owner,"with-gear",body).getBody()).get("data");
        assertThat(order.at("/packages/0/discountAmount").asText()).isEqualTo("168.00");
        assertThat(order.at("/totalAmount").asText()).isEqualTo("1702.00");
        cancel(order.get("id").asText(),owner,"release-gear");
        assertThat(scalar("SELECT count(*) FROM equipment_rental WHERE status='RESERVED'")).isZero();
    }

    @Test
    void concurrentPackageAttemptsLeaveOnlyOneSetOfHolds() throws Exception {
        var body = packageBody();
        body.put("expectedTotal","1422.00");
        body.put("contact",requestBody(List.of()).get("contact"));
        String owner = token(ownerId,"CUSTOMER");
        var gate = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> buy = () -> {
                gate.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    return create(owner,java.util.UUID.randomUUID().toString(),body).getStatusCode().value();
                } catch (HttpClientErrorException ex) {
                    assertThat(ex.getResponseBodyAsString()).contains("BOOKING_CONFLICT");
                    return ex.getStatusCode().value();
                }
            };
            var left = pool.submit(buy);
            var right = pool.submit(buy);
            assertThat(List.of(left.get(), right.get())).containsExactlyInAnyOrder(201,409);
        }
        assertThat(scalar("SELECT count(*) FROM customer_order")).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM order_package")).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM order_item")).isEqualTo(3);
        assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isEqualTo(2);
    }

    @Test
    void consecutiveTicketsOnlyDiscountContinuousUnits() throws Exception {
        execute("""
                INSERT INTO ski_session(ski_product_id,start_at,end_at,capacity)
                SELECT ski_product_id,start_at + n * interval '1 day',end_at + n * interval '1 day',10
                FROM ski_session CROSS JOIN generate_series(1,2) AS n ORDER BY n
                """);
        var body = new java.util.HashMap<String,Object>();
        body.put("lodgingSelections",List.of());
        body.put("skiSelections",List.of(Map.of("skiSessionId","3","quantity",2),
                Map.of("skiSessionId","1","quantity",2),Map.of("skiSessionId","2","quantity",1)));
        var quote = client().post().uri("/api/v1/quotes").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        assertThat(JSON.readTree(quote).at("/data/totalAmount").asText()).isEqualTo("470.00");
        body.put("contact",requestBody(List.of()).get("contact"));
        body.put("expectedTotal","470.00");
        var order = JSON.readTree(create(token(ownerId,"CUSTOMER"),"tickets",body).getBody()).get("data");
        assertThat(order.at("/totalAmount").asText()).isEqualTo("470.00");
        assertThat(order.at("/items/0/priceExplanation/multiDayDiscount").asText()).isEqualTo("10.00");
        assertThat(scalar("SELECT sum(reserved_quantity) FROM ski_session")).isEqualTo(5);
    }

    @Test
    void packageUsesBetterSavingOnce() throws Exception {
        var body = packageBody();
        execute("UPDATE package_offer SET stay_nights=2,pricing_value=0.01");
        var pack = JSON.valueToTree(body).at("/packageSelections/0");
        ((tools.jackson.databind.node.ObjectNode) pack.at("/components/0")).put("endAt","2027-12-22T11:00:00+08:00");
        body.put("packageSelections",List.of(pack));
        var quote = client().post().uri("/api/v1/quotes").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
        assertThat(JSON.readTree(quote).at("/data/packages/0/discountSource").asText()).isEqualTo("MULTI_DAY");
        body.put("contact",requestBody(List.of()).get("contact"));
        body.put("expectedTotal","2722.00");
        var order = JSON.readTree(create(token(ownerId,"CUSTOMER"),"better",body).getBody()).get("data");
        assertThat(order.at("/packages/0/discountAmount").asText()).isEqualTo("128.00");
        assertThat(order.at("/items/0/priceExplanation/packageDiscount").asText()).isEqualTo("128.00");
    }

    private String publish(String admin, String rule) {
        return client().post().uri(ADMIN + "price-rules").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).body(rule).retrieve().body(String.class);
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
