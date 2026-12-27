package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.verification.application.VerificationApplicationService;
import edu.sysu.snowfield.verification.application.VerificationCommand;
import edu.sysu.snowfield.verification.application.VerificationIssuePort.IssuedCode;
import edu.sysu.snowfield.verification.application.VerificationResult;
import edu.sysu.snowfield.verification.domain.VerificationCodeGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 核销签发/作废/核销事务的真实 PostgreSQL 测试。 */
class VerificationApplicationIT extends AbstractPostgresIntegrationTest {

    @Autowired
    private VerificationApplicationService verificationService;

    private long userId;
    private long orderId;
    private long skiItemId;
    private long liftItemId;
    private OffsetDateTime from;
    private OffsetDateTime until;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, price_rule, package_offer
                RESTART IDENTITY CASCADE
                """);
        execute("INSERT INTO app_user (email,password_hash,display_name) VALUES ('ver@example.com','x','核销用户')");
        userId = scalar("SELECT user_id FROM app_user WHERE email='ver@example.com'");
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        long campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("INSERT INTO customer_order (order_no,user_id,campground_id,status,total_amount,create_idempotency_key,create_request_fingerprint,expires_at) "
                + "VALUES ('VER-ORDER'," + userId + "," + campgroundId + ",'CONFIRMED',200.00,'ver-key','fp',now()+interval '15 min')");
        orderId = scalar("SELECT order_id FROM customer_order WHERE order_no='VER-ORDER'");
        execute("INSERT INTO order_item (order_id,item_type,item_name_snapshot,status,quantity,unit_price,subtotal) VALUES ("
                + orderId + ",'SKI_TICKET','滑雪票','CONFIRMED',2,100.00,200.00)");
        skiItemId = scalar("SELECT order_item_id FROM order_item WHERE order_id=" + orderId + " AND item_type='SKI_TICKET'");
        execute("INSERT INTO customer_order (order_no,user_id,campground_id,status,total_amount,create_idempotency_key,create_request_fingerprint,expires_at) "
                + "VALUES ('VER-ORDER-LIFT'," + userId + "," + campgroundId + ",'CONFIRMED',90.00,'ver-key-lift','fp2',now()+interval '15 min')");
        long liftOrderId = scalar("SELECT order_id FROM customer_order WHERE order_no='VER-ORDER-LIFT'");
        execute("INSERT INTO order_item (order_id,item_type,item_name_snapshot,status,quantity,unit_price,subtotal) VALUES ("
                + liftOrderId + ",'LIFT_SLOT','缆车时段','CONFIRMED',1,90.00,90.00)");
        liftItemId = scalar("SELECT order_item_id FROM order_item WHERE order_id=" + liftOrderId);
        execute("INSERT INTO ski_product (campground_id,code,name,product_kind,base_price) VALUES ("
                + campgroundId + ",'SKU','雪票','SKI_TICKET',100.00)");
        long productId = scalar("SELECT ski_product_id FROM ski_product WHERE code='SKU'");
        from = OffsetDateTime.now(ZoneOffset.ofHours(8)).minusMinutes(10);
        until = from.plusHours(3);
        execute("INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity,reserved_quantity) VALUES ("
                + productId + ",'" + from + "','" + until + "',10,2)");
        long sessionId = scalar("SELECT ski_session_id FROM ski_session");
        execute("INSERT INTO ski_booking (order_item_id,ski_session_id,quantity) VALUES (" + skiItemId + "," + sessionId + ",2)");
        execute("INSERT INTO lift (campground_id,code,name) VALUES (" + campgroundId + ",'L','一号缆车')");
        long liftId = scalar("SELECT lift_id FROM lift WHERE code='L'");
        execute("INSERT INTO lift_slot (lift_id,start_at,end_at,capacity,reserved_quantity,base_price) VALUES ("
                + liftId + ",'" + from + "','" + from.plusHours(1) + "',10,1,90.00)");
    }

    @Test
    void issueCreatesOneTokenPerQuantityAndPlainTextIsNotStored() throws SQLException {
        List<IssuedCode> issued = verificationService.issueForOrder(orderId);
        assertThat(issued).hasSize(2);
        assertThat(issued).allSatisfy(code -> assertThat(code.tokenCode()).startsWith("SF-"));
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE order_item_id=" + skiItemId)).isEqualTo(2);
        for (IssuedCode code : issued) {
            String hash = VerificationCodeGenerator.sha256Hex(code.tokenCode());
            assertThat(scalar("SELECT count(*) FROM verification_token WHERE token_hash='" + hash + "'"))
                    .isEqualTo(1);
            assertThat(textScalar("SELECT token_hash FROM verification_token WHERE token_id=" + code.tokenId()))
                    .isEqualTo(hash);
        }
        // 明文不落库：任何列的文本都不包含签发码。
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE token_hash LIKE 'SF-%'")).isZero();
    }

    @Test
    void issueIsIdempotentForAlreadyIssuedItems() throws SQLException {
        verificationService.issueForOrder(orderId);
        assertThat(verificationService.issueForOrder(orderId)).isEmpty();
        assertThat(scalar("SELECT count(*) FROM verification_token WHERE order_item_id=" + skiItemId)).isEqualTo(2);
    }

    @Test
    void verifyAcceptsOnceAndReplaysByIdempotencyKey() throws SQLException {
        IssuedCode code = verificationService.issueForOrder(orderId).get(0);
        VerificationCommand command = new VerificationCommand(code.tokenCode(), null, "ver-ok", userId);
        VerificationResult accepted = verificationService.verify(command);
        assertThat(accepted.accepted()).isTrue();
        assertThat(accepted.replayed()).isFalse();
        assertThat(textScalar("SELECT status FROM verification_token WHERE token_id=" + code.tokenId()))
                .isEqualTo("USED");

        VerificationResult replay = verificationService.verify(command);
        assertThat(replay.accepted()).isTrue();
        assertThat(replay.replayed()).isTrue();
        assertThat(replay.eventId()).isEqualTo(accepted.eventId());
        assertThat(scalar("SELECT count(*) FROM verification_event WHERE token_id=" + code.tokenId())).isEqualTo(1);
    }

    @Test
    void differentKeyOnUsedTokenReturnsAlreadyVerified() throws SQLException {
        IssuedCode code = verificationService.issueForOrder(orderId).get(0);
        verificationService.verify(new VerificationCommand(code.tokenCode(), null, "k1", userId));
        assertThatThrownBy(() -> verificationService.verify(
                new VerificationCommand(code.tokenCode(), null, "k2", userId)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_VERIFIED);
    }

    @Test
    void sameKeyDifferentRequestReturnsIdempotencyConflict() throws SQLException {
        List<IssuedCode> codes = verificationService.issueForOrder(orderId);
        verificationService.verify(new VerificationCommand(codes.get(0).tokenCode(), null, "k1", userId));
        assertThatThrownBy(() -> verificationService.verify(
                new VerificationCommand(codes.get(1).tokenCode(), null, "k1", userId)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
    }

    @Test
    void unknownCodeReturnsNotFoundWithoutEvent() throws SQLException {
        assertThatThrownBy(() -> verificationService.verify(
                new VerificationCommand("SF-NOTEXIST", null, "k1", userId)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VERIFICATION_CODE_NOT_FOUND);
        assertThat(scalar("SELECT count(*) FROM verification_event")).isZero();
    }

    @Test
    void voidTokenWritesRejectedEventAndReplaysFailure() throws SQLException {
        IssuedCode code = verificationService.issueForOrder(orderId).get(0);
        verificationService.voidForOrder(orderId);
        assertThat(textScalar("SELECT status FROM verification_token WHERE token_id=" + code.tokenId()))
                .isEqualTo("VOID");
        VerificationCommand command = new VerificationCommand(code.tokenCode(), null, "void-key", userId);
        VerificationResult rejected = verificationService.verify(command);
        assertThat(rejected.accepted()).isFalse();
        assertThat(rejected.failureCode()).isEqualTo(ErrorCode.VERIFICATION_CODE_VOID.name());
        assertThat(textScalar("SELECT result FROM verification_event WHERE event_id=" + rejected.eventId()))
                .isEqualTo("REJECTED");
        VerificationResult replay = verificationService.verify(command);
        assertThat(replay.replayed()).isTrue();
        assertThat(replay.failureCode()).isEqualTo(ErrorCode.VERIFICATION_CODE_VOID.name());
        assertThat(scalar("SELECT count(*) FROM verification_event")).isEqualTo(1);
    }

    @Test
    void slotMismatchWritesRejectedEvent() throws SQLException {
        long otherSlotId = scalar("SELECT lift_slot_id FROM lift_slot");
        IssuedCode code = verificationService.issueForOrder(orderId).get(0);
        VerificationResult rejected = verificationService.verify(
                new VerificationCommand(code.tokenCode(), otherSlotId, "mismatch", userId));
        assertThat(rejected.accepted()).isFalse();
        assertThat(rejected.failureCode()).isEqualTo(ErrorCode.VERIFICATION_SLOT_MISMATCH.name());
    }

    @Test
    void cancelledOrderVoidsUnusedTokenOnly() throws Exception {
        List<IssuedCode> codes = verificationService.issueForOrder(orderId);
        verificationService.verify(new VerificationCommand(codes.get(0).tokenCode(), null, "used-first", userId));
        verificationService.voidForOrder(orderId);
        assertThat(textScalar("SELECT status FROM verification_token WHERE token_id=" + codes.get(0).tokenId()))
                .isEqualTo("USED");
        assertThat(textScalar("SELECT status FROM verification_token WHERE token_id=" + codes.get(1).tokenId()))
                .isEqualTo("VOID");
    }

    @Test
    void twoDifferentAdmissionsSerializeAndCompleteExactlyOnce() throws Exception {
        var codes = verificationService.issueForOrder(orderId);
        var gate = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = codes.stream().map(code -> pool.submit(() -> {
                gate.await(10, TimeUnit.SECONDS);
                return verificationService.verify(new VerificationCommand(
                        code.tokenCode(), null, "ticket-" + code.tokenId(), userId));
            })).toList();
            for (var result : results) assertThat(result.get(15, TimeUnit.SECONDS).accepted()).isTrue();
        }
        assertThat(textScalar("SELECT status FROM customer_order WHERE order_id=" + orderId)).isEqualTo("COMPLETED");
        assertThat(textScalar("SELECT status FROM order_item WHERE order_item_id=" + skiItemId)).isEqualTo("FULFILLED");
        assertThat(textScalar("SELECT string_agg(to_status, ',' ORDER BY history_id) FROM order_status_history "
                + "WHERE order_id=" + orderId)).isEqualTo("IN_USE,COMPLETED");
        assertThat(textScalar("SELECT string_agg(to_status, ',' ORDER BY history_id) FROM order_item_status_history "
                + "WHERE order_item_id=" + skiItemId)).isEqualTo("IN_USE,FULFILLED");
    }

    @Test
    void onePassCompletesOrderWithoutSkippingOrderHistory() throws SQLException {
        long liftOrder = scalar("SELECT order_id FROM order_item WHERE order_item_id=" + liftItemId);
        execute("INSERT INTO lift_booking(order_item_id,lift_slot_id,quantity) SELECT "
                + liftItemId + ",lift_slot_id,1 FROM lift_slot");
        IssuedCode pass = verificationService.issueForOrder(liftOrder).get(0);
        var command = new VerificationCommand(pass.tokenCode(), null, "single", userId);
        assertThat(verificationService.verify(command).accepted()).isTrue();
        assertThat(verificationService.verify(command).replayed()).isTrue();
        assertThat(textScalar("SELECT status FROM customer_order WHERE order_id=" + liftOrder)).isEqualTo("COMPLETED");
        assertThat(textScalar("SELECT string_agg(to_status, ',' ORDER BY history_id) FROM order_status_history "
                + "WHERE order_id=" + liftOrder)).isEqualTo("IN_USE,COMPLETED");
    }

    @Test
    void concurrentVerificationAcceptsExactlyOnce() throws Exception {
        IssuedCode code = verificationService.issueForOrder(orderId).get(0);
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<VerificationResult> r1 = new AtomicReference<>();
        AtomicReference<VerificationResult> r2 = new AtomicReference<>();
        AtomicReference<Throwable> e1 = new AtomicReference<>();
        AtomicReference<Throwable> e2 = new AtomicReference<>();
        Runnable task1 = () -> runAfter(start, () -> {
            try {
                r1.set(verificationService.verify(new VerificationCommand(
                        code.tokenCode(), null, "concurrent-1", userId)));
            } catch (Throwable ex) {
                e1.set(ex);
            }
        });
        Runnable task2 = () -> runAfter(start, () -> {
            try {
                r2.set(verificationService.verify(new VerificationCommand(
                        code.tokenCode(), null, "concurrent-2", userId)));
            } catch (Throwable ex) {
                e2.set(ex);
            }
        });
        pool.submit(task1);
        pool.submit(task2);
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        // 哪个线程先拿到令牌行锁是不确定的；只要求恰好一个 ACCEPTED、另一个 ALREADY_VERIFIED。
        int accepted = (r1.get() != null && r1.get().accepted() ? 1 : 0)
                + (r2.get() != null && r2.get().accepted() ? 1 : 0);
        int alreadyVerified = 0;
        if (e1.get() instanceof BusinessException be1 && be1.getErrorCode() == ErrorCode.ALREADY_VERIFIED) {
            alreadyVerified++;
        }
        if (e2.get() instanceof BusinessException be2 && be2.getErrorCode() == ErrorCode.ALREADY_VERIFIED) {
            alreadyVerified++;
        }
        assertThat(accepted).isEqualTo(1);
        assertThat(alreadyVerified).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM verification_event WHERE result='ACCEPTED'")).isEqualTo(1);
    }

    private static void runAfter(CountDownLatch latch, Runnable body) {
        try {
            latch.await();
            body.run();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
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
}
