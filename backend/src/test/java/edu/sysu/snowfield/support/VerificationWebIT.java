package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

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

/** 核销的真实 HTTP/PostgreSQL 闭环：签发、ADMIN 权限、幂等、错误码与并发。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class VerificationWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private AccessTokenPort accessTokens;

    private long ownerId;
    private long adminId;
    private long otherAdminId;
    private long skiSessionId;
    private long liftSlotId;
    private OffsetDateTime from;
    private OffsetDateTime until;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, price_rule, package_offer,
                               lodging_reservation
                RESTART IDENTITY CASCADE
                """);
        execute("""
                INSERT INTO app_user (email,password_hash,display_name) VALUES
                  ('vf-owner@example.com','x','订单用户'),
                  ('vf-admin@example.com','x','管理员'),
                  ('vf-admin2@example.com','x','管理员2')
                """);
        ownerId = scalar("SELECT user_id FROM app_user WHERE email='vf-owner@example.com'");
        adminId = scalar("SELECT user_id FROM app_user WHERE email='vf-admin@example.com'");
        otherAdminId = scalar("SELECT user_id FROM app_user WHERE email='vf-admin2@example.com'");
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        long campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("INSERT INTO ski_product (campground_id,code,name,product_kind,base_price) VALUES ("
                + campgroundId + ",'VFSKI','验证雪票','SKI_TICKET',100.00)");
        long productId = scalar("SELECT ski_product_id FROM ski_product WHERE code='VFSKI'");
        // 创建订单要求场次尚未开始；签发后再把令牌有效期前移到当前，模拟用户到场合规核销。
        from = OffsetDateTime.now(ZoneOffset.ofHours(8)).plusDays(1);
        until = from.plusHours(3);
        execute("INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity,reserved_quantity) VALUES ("
                + productId + ",'" + from + "','" + until + "',100,0)");
        skiSessionId = scalar("SELECT ski_session_id FROM ski_session");
        execute("INSERT INTO lift (campground_id,code,name) VALUES (" + campgroundId + ",'VFLIFT','验证缆车')");
        long liftId = scalar("SELECT lift_id FROM lift WHERE code='VFLIFT'");
        execute("INSERT INTO lift_slot (lift_id,start_at,end_at,capacity,reserved_quantity,base_price) VALUES ("
                + liftId + ",'" + from + "','" + until + "',100,0,90.00)");
        liftSlotId = scalar("SELECT lift_slot_id FROM lift_slot");
    }

    @Test
    void successfulPaymentIssuesPlainCodesOnceAndReplayDoesNotReissue() throws Exception {
        String orderId = createWinterOrder("pay-issue");
        ResponseEntity<String> paid = pay(orderId, "pay-key-1", "SUCCESS", token(ownerId, "CUSTOMER"));
        assertThat(paid.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode codes = JSON.readTree(paid.getBody()).get("data").get("verificationCodes");
        assertThat(codes).hasSize(3); // 滑雪2 + 缆车1
        for (JsonNode code : codes) {
            assertThat(code.get("tokenCode").asText()).startsWith("SF-");
            assertThat(code.get("tokenId").asText()).isNotBlank();
        }
        assertThat(scalar("SELECT count(*) FROM verification_token")).isEqualTo(3);
        // 明文不落库
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE token_hash LIKE 'SF-%'")).isZero();

        String firstPaymentId = JSON.readTree(paid.getBody()).get("data").get("id").asText();
        ResponseEntity<String> replay = pay(orderId, "pay-key-1", "SUCCESS", token(ownerId, "CUSTOMER"));
        assertThat(JSON.readTree(replay.getBody()).get("data").get("id").asText()).isEqualTo(firstPaymentId);
        assertThat(JSON.readTree(replay.getBody()).get("data").get("verificationCodes")).isEmpty();
        assertThat(scalar("SELECT count(*) FROM verification_token")).isEqualTo(3);
    }

    @Test
    void missingSlotRejectsAndReplaysWithoutConsumingToken() throws Exception {
        String orderId = createWinterOrder("missing-slot");
        JsonNode codes = JSON.readTree(pay(orderId, "slot-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes");
        makeTokensCurrentlyValid();
        String plain = codes.get(0).get("tokenCode").asText();
        String admin = token(adminId, "ADMIN");
        for (int attempt = 0; attempt < 2; attempt++) {
            assertError(() -> verify(plain, Long.MAX_VALUE, "invalid-slot", admin),
                    HttpStatus.CONFLICT, "VERIFICATION_SLOT_MISMATCH");
        }
        assertThat(scalar("SELECT count(*) FROM verification_event WHERE result='REJECTED' AND lift_slot_id IS NULL"))
                .isEqualTo(1);
        assertThat(verify(plain, null, "correct-slot", admin).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void adminCanVerifyWithPlainCodeAndIdempotentReplay() throws Exception {
        String orderId = createWinterOrder("verify-ok");
        JsonNode codes = JSON.readTree(pay(orderId, "verify-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes");
        makeTokensCurrentlyValid();
        String plain = codes.get(0).get("tokenCode").asText();

        ResponseEntity<String> verified = verify(plain, null, "verify-key-1", token(adminId, "ADMIN"));
        assertThat(verified.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = JSON.readTree(verified.getBody()).get("data");
        assertThat(data.get("status").asText()).isEqualTo("USED");
        assertThat(data.get("result").asText()).isEqualTo("ACCEPTED");
        assertThat(data.get("operatorId").asText()).isEqualTo(Long.toString(adminId));
        assertThat(data.get("verificationEventId").asText()).isNotBlank();

        ResponseEntity<String> replay = verify(plain, null, "verify-key-1", token(adminId, "ADMIN"));
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(replay.getBody()).get("data").get("verificationEventId").asText())
                .isEqualTo(data.get("verificationEventId").asText());
        assertThat(scalar("SELECT count(*) FROM verification_event")).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM order_status_history WHERE to_status='IN_USE'")).isOne();
        assertThat(scalar("SELECT count(*) FROM order_item_status_history WHERE reason='TICKET_VERIFIED'")).isOne();
    }

    @Test
    void customerCannotVerifyAndUnknownCodeReturns404() throws Exception {
        String orderId = createWinterOrder("verify-auth");
        String plain = JSON.readTree(pay(orderId, "auth-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes").get(0).get("tokenCode").asText();

        assertError(() -> verify(plain, null, "k1", token(ownerId, "CUSTOMER")),
                HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(() -> verify("SF-NOTFOUND", null, "k2", token(adminId, "ADMIN")),
                HttpStatus.NOT_FOUND, "VERIFICATION_CODE_NOT_FOUND");
        assertError(() -> verify(plain, null, null, token(adminId, "ADMIN")),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
    }

    @Test
    void duplicateVerificationByIdempotencyConflictAndAlreadyVerified() throws Exception {
        String orderId = createWinterOrder("verify-conflict");
        JsonNode codes = JSON.readTree(pay(orderId, "conflict-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes");
        makeTokensCurrentlyValid();
        verify(codes.get(0).get("tokenCode").asText(), null, "k-same", token(adminId, "ADMIN"));
        assertError(() -> verify(codes.get(1).get("tokenCode").asText(), null, "k-same", token(adminId, "ADMIN")),
                HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT");
        assertError(() -> verify(codes.get(0).get("tokenCode").asText(), null, "k-other", token(adminId, "ADMIN")),
                HttpStatus.CONFLICT, "ALREADY_VERIFIED");
    }

    @Test
    void cancellationVoidsIssuedCodesAndRejectedIsRecorded() throws Exception {
        String orderId = createWinterOrder("verify-void");
        String plain = JSON.readTree(pay(orderId, "void-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes").get(0).get("tokenCode").asText();
        ResponseEntity<String> cancelled = cancel(orderId, "void-cancel");
        assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);

        assertError(() -> verify(plain, null, "void-verify", token(adminId, "ADMIN")),
                HttpStatus.CONFLICT, "VERIFICATION_CODE_VOID");
        assertThat(textScalar("SELECT result FROM verification_event")).isEqualTo("REJECTED");
        assertThat(textScalar("SELECT failure_code FROM verification_event"))
                .isEqualTo("VERIFICATION_CODE_VOID");
    }

    @Test
    void twoAdminsConcurrentVerifyOnlyOneAccepted() throws Exception {
        String orderId = createWinterOrder("verify-concurrent");
        String plain = JSON.readTree(pay(orderId, "conc-pay", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).get("data").get("verificationCodes").get(0).get("tokenCode").asText();
        makeTokensCurrentlyValid();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        for (int i = 0; i < 2; i++) {
            final int n = i;
            pool.submit(() -> {
                try {
                    start.await();
                    ResponseEntity<String> response = verify(plain, null, "conc-key-" + n,
                            token(n == 0 ? adminId : otherAdminId, "ADMIN"));
                    if (response.getStatusCode().is2xxSuccessful()) {
                        ok.incrementAndGet();
                    }
                } catch (HttpClientErrorException ex) {
                    if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                        conflict.incrementAndGet();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        assertThat(ok.get()).isEqualTo(1);
        assertThat(conflict.get()).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM verification_event WHERE result='ACCEPTED'")).isEqualTo(1);
    }

    private ResponseEntity<String> cancel(String orderId, String key) {
        return client().post().uri("/api/v1/orders/{id}/cancel", orderId)
                .header("Authorization", "Bearer " + token(ownerId, "CUSTOMER"))
                .header("Idempotency-Key", key)
                .retrieve().toEntity(String.class);
    }

    @Test
    void firstAndLastAdmissionsBothPreventWholeOrderRefund() throws Exception {
        String id = createWinterOrder("admissions");
        JsonNode codes = JSON.readTree(pay(id, "paid", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).at("/data/verificationCodes");
        makeTokensCurrentlyValid();
        assertThat(codes).hasSize(3);
        for (int i = 0; i < codes.size(); i++) {
            verify(codes.get(i).get("tokenCode").asText(), null, "use-" + i, token(adminId, "ADMIN"));
            int n = i + 1;
            assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo(n == 3 ? "COMPLETED" : "IN_USE");
            assertThat(scalar("""
                    SELECT count(*) FROM order_item i WHERE status <> CASE
                        WHEN (SELECT count(*) FROM verification_token t
                              WHERE t.order_item_id=i.order_item_id AND t.status='USED') = i.quantity THEN 'FULFILLED'
                        WHEN EXISTS (SELECT 1 FROM verification_token t
                              WHERE t.order_item_id=i.order_item_id AND t.status='USED') THEN 'IN_USE'
                        ELSE 'CONFIRMED' END
                    """)).isZero();
            assertError(() -> cancel(id, "cancel-" + n), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
            assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='USED'")).isEqualTo(n);
            assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='UNUSED'")).isEqualTo(3 - n);
            assertThat(textScalar("SELECT status FROM payment")).isEqualTo("SUCCEEDED");
            assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isEqualTo(2);
            assertThat(scalar("SELECT reserved_quantity FROM lift_slot")).isOne();
            assertThat(scalar("SELECT count(*) FROM order_status_history WHERE to_status='CANCELLED'")).isZero();
        }
    }

    @Test
    void rejectedAdmissionDoesNotPreventRefund() throws Exception {
        String id = createWinterOrder("not-yet-valid");
        String code = JSON.readTree(pay(id, "paid", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).at("/data/verificationCodes/0/tokenCode").asText();
        assertError(() -> verify(code, null, "too-early", token(adminId, "ADMIN")),
                HttpStatus.CONFLICT, "VERIFICATION_CODE_EXPIRED");
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("CONFIRMED");
        assertThat(cancel(id, "still-refundable").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(textScalar("SELECT status FROM payment")).isEqualTo("REFUNDED");
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='VOID'")).isEqualTo(3);
    }

    @Test
    void cancelAndVerifyHaveOnlyOneWinner() throws Exception {
        String id = createWinterOrder("race");
        String code = JSON.readTree(pay(id, "paid", "SUCCESS", token(ownerId, "CUSTOMER"))
                .getBody()).at("/data/verificationCodes/0/tokenCode").asText();
        makeTokensCurrentlyValid();
        var gate = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var admission = pool.submit(() -> {
                gate.await(10, TimeUnit.SECONDS);
                try {
                    verify(code, null, "admit", token(adminId, "ADMIN"));
                    return true;
                } catch (HttpClientErrorException e) {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(JSON.readTree(e.getResponseBodyAsString()).at("/error/code").asText())
                            .isEqualTo("VERIFICATION_CODE_VOID");
                    return false;
                }
            });
            var refund = pool.submit(() -> {
                gate.await(10, TimeUnit.SECONDS);
                try {
                    cancel(id, "cancel");
                    return true;
                } catch (HttpClientErrorException e) {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(JSON.readTree(e.getResponseBodyAsString()).at("/error/code").asText())
                            .isEqualTo("INVALID_STATE_TRANSITION");
                    return false;
                }
            });
            boolean used = admission.get(20, TimeUnit.SECONDS);
            assertThat(refund.get(20, TimeUnit.SECONDS)).isNotEqualTo(used);
            assertThat(textScalar("SELECT status FROM payment")).isEqualTo(used ? "SUCCEEDED" : "REFUNDED");
            assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='USED'")).isEqualTo(used ? 1 : 0);
            assertThat(scalar("SELECT count(*) FROM verification_token WHERE status='VOID'")).isEqualTo(used ? 0 : 3);
            assertThat(scalar("SELECT reserved_quantity FROM ski_session")).isEqualTo(used ? 2 : 0);
            assertThat(scalar("SELECT reserved_quantity FROM lift_slot")).isEqualTo(used ? 1 : 0);
        }
    }

    private String createWinterOrder(String key) throws Exception {
        Map<String, Object> body = Map.of(
                "expectedTotal", "290.00",
                "contact", Map.of("name", "核销联系人", "phone", "+8613800000000"),
                "lodgingSelections", List.of(),
                "packageSelections", List.of(),
                "skiSelections", List.of(Map.of("skiSessionId", Long.toString(skiSessionId), "quantity", 2)),
                "liftSelections", List.of(Map.of("liftSlotId", Long.toString(liftSlotId), "quantity", 1)),
                "equipmentSelections", List.of());
        ResponseEntity<String> created = client().post().uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token(ownerId, "CUSTOMER"))
                .header("Idempotency-Key", key)
                .body(JSON.writeValueAsString(body)).retrieve().toEntity(String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return JSON.readTree(created.getBody()).get("data").get("id").asText();
    }

    private ResponseEntity<String> pay(String orderId, String key, String outcome, String token) {
        return client().post().uri("/api/v1/orders/{id}/payments/simulate", orderId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .body("{\"desiredOutcome\":\"" + outcome + "\"}")
                .retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> verify(String tokenCode, Long liftSlotId, String key, String token) {
        var request = client().post().uri("/api/v1/verifications")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token);
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        StringBuilder body = new StringBuilder("{\"tokenCode\":\"").append(tokenCode).append("\"");
        if (liftSlotId != null) {
            body.append(",\"liftSlotId\":").append(liftSlotId);
        }
        body.append("}");
        return request.body(body.toString()).retrieve().toEntity(String.class);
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

    /** 模拟用户到场：把尚未开始的场次窗口前移到当前，使令牌处于有效期内。 */
    private void makeTokensCurrentlyValid() throws SQLException {
        execute("UPDATE verification_token SET valid_from = now() - interval '5 min', "
                + "valid_until = now() + interval '1 hour'");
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
