package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** V7滑雪/缆车容量和核销不可绕过约束的真实PostgreSQL反例。 */
class WinterActivityConstraintIT extends AbstractPostgresIntegrationTest {

    private long userId;
    private long campgroundId;
    private long orderItemId;

    @BeforeEach
    void setUp() throws SQLException {
        execute("TRUNCATE TABLE user_role, app_user, campground, price_rule, package_offer RESTART IDENTITY CASCADE");
        execute("INSERT INTO app_user (email,password_hash,display_name) VALUES ('winter@example.com','x','冬季管理员')");
        userId = scalar("SELECT user_id FROM app_user WHERE email='winter@example.com'");
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("""
                INSERT INTO customer_order
                  (order_no,user_id,campground_id,status,total_amount,create_idempotency_key,
                   create_request_fingerprint,expires_at)
                VALUES ('WINTER-ORDER',%d,%d,'PENDING_PAYMENT',100.00,'winter-order','fp',now()+interval '15 min')
                """.formatted(userId, campgroundId));
        long orderId = scalar("SELECT order_id FROM customer_order WHERE order_no='WINTER-ORDER'");
        execute("""
                INSERT INTO order_item (order_id,item_type,item_name_snapshot,status,quantity,unit_price,subtotal)
                VALUES (%d,'SKI_TICKET','测试票','HELD',1,100.00,100.00)
                """.formatted(orderId));
        orderItemId = scalar("SELECT order_item_id FROM order_item WHERE order_id=" + orderId);
    }

    @Test
    void skiProductKindAndStatusAreClosedEnums() {
        assertThatThrownBy(() -> execute("""
                INSERT INTO ski_product (campground_id,code,name,product_kind,base_price,status)
                VALUES (%d,'BAD','错误产品','RENTAL',10.00,'ACTIVE')
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_product_kind");
        assertThatThrownBy(() -> execute("""
                INSERT INTO ski_product (campground_id,code,name,product_kind,base_price,status)
                VALUES (%d,'BAD2','错误产品','SKI_TICKET',10.00,'DELETED')
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_product_status");
    }

    @Test
    void skiSessionCapacityCannotOversellOrGoNegative() throws SQLException {
        long productId = insertProduct();
        assertThatThrownBy(() -> execute("""
                INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity,reserved_quantity)
                VALUES (%d,'2027-12-20T09:00+08','2027-12-20T12:00+08',10,11)
                """.formatted(productId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_session_reserved");
        assertThatThrownBy(() -> execute("""
                INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity,reserved_quantity)
                VALUES (%d,'2027-12-21T09:00+08','2027-12-21T12:00+08',10,-1)
                """.formatted(productId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_session_reserved");
    }

    @Test
    void skiSessionNaturalKeyAndTimeRangeAreEnforced() throws SQLException {
        long productId = insertProduct();
        insertSession(productId);
        assertThatThrownBy(() -> insertSession(productId)).isInstanceOf(SQLException.class)
                .hasMessageContaining("uq_ski_session_product_start");
        assertThatThrownBy(() -> execute("""
                INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity)
                VALUES (%d,'2027-12-21T12:00+08','2027-12-21T09:00+08',10)
                """.formatted(productId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_session_time");
    }

    @Test
    void skiBookingRequiresPositiveQuantityAndOneRowPerOrderItem() throws SQLException {
        long productId = insertProduct();
        insertSession(productId);
        long sessionId = scalar("SELECT ski_session_id FROM ski_session");
        assertThatThrownBy(() -> execute("INSERT INTO ski_booking (order_item_id,ski_session_id,quantity) VALUES (%d,%d,0)"
                .formatted(orderItemId, sessionId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_ski_booking_quantity");
        execute("INSERT INTO ski_booking (order_item_id,ski_session_id,quantity) VALUES (%d,%d,1)"
                .formatted(orderItemId, sessionId));
        assertThatThrownBy(() -> execute("INSERT INTO ski_booking (order_item_id,ski_session_id,quantity) VALUES (%d,%d,1)"
                .formatted(orderItemId, sessionId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("uq_ski_booking_order_item");
    }

    @Test
    void liftSlotCapacityAndNaturalKeyAreEnforced() throws SQLException {
        long liftId = insertLift();
        insertLiftSlot(liftId);
        assertThatThrownBy(() -> insertLiftSlot(liftId)).isInstanceOf(SQLException.class)
                .hasMessageContaining("uq_lift_slot_lift_start");
        assertThatThrownBy(() -> execute("""
                INSERT INTO lift_slot (lift_id,start_at,end_at,capacity,reserved_quantity)
                VALUES (%d,'2027-12-21T09:00+08','2027-12-21T10:00+08',20,21)
                """.formatted(liftId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_lift_slot_reserved");
        assertThatThrownBy(() -> execute("""
                INSERT INTO lift_slot (lift_id,start_at,end_at,capacity,base_price)
                VALUES (%d,'2027-12-22T09:00+08','2027-12-22T10:00+08',20,-0.01)
                """.formatted(liftId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_lift_slot_price");
    }

    @Test
    void tokenHashStatusAndValidityAreEnforced() {
        assertThatThrownBy(() -> insertToken("not-a-hash", "UNUSED", 1)).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_verification_token_hash");
        assertThatThrownBy(() -> insertToken("a".repeat(64), "MISSING", 1)).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_verification_token_status");
        assertThatThrownBy(() -> insertToken("b".repeat(64), "UNUSED", -1)).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_verification_token_time");
    }

    @Test
    void oneTokenCanHaveOnlyOneAcceptedEventButManyRejectedEvents() throws SQLException {
        insertToken("c".repeat(64), "UNUSED", 1);
        long tokenId = scalar("SELECT token_id FROM verification_token");
        execute(eventSql(tokenId, "REJECTED", "reject-1"));
        assertThatCode(() -> execute(eventSql(tokenId, "REJECTED", "reject-2"))).doesNotThrowAnyException();
        execute(eventSql(tokenId, "ACCEPTED", "accept-1"));
        assertThatThrownBy(() -> execute(eventSql(tokenId, "ACCEPTED", "accept-2")))
                .isInstanceOf(SQLException.class).hasMessageContaining("uq_verification_event_accepted_token");
        assertThat(scalar("SELECT count(*) FROM verification_event WHERE result='REJECTED'")).isEqualTo(2);
    }

    @Test
    void verificationIdempotencyKeyIsScopedToOperator() throws SQLException {
        insertToken("d".repeat(64), "UNUSED", 1);
        long tokenId = scalar("SELECT token_id FROM verification_token");
        execute(eventSql(tokenId, "REJECTED", "same"));
        assertThatThrownBy(() -> execute(eventSql(tokenId, "REJECTED", "same")))
                .isInstanceOf(SQLException.class).hasMessageContaining("uq_verification_operator_idempotency");
    }

    private long insertProduct() throws SQLException {
        execute("""
                INSERT INTO ski_product (campground_id,code,name,product_kind,base_price)
                VALUES (%d,'DAY','日票','SKI_TICKET',100.00)
                """.formatted(campgroundId));
        return scalar("SELECT ski_product_id FROM ski_product WHERE code='DAY'");
    }

    private void insertSession(long productId) throws SQLException {
        execute("""
                INSERT INTO ski_session (ski_product_id,start_at,end_at,capacity)
                VALUES (%d,'2027-12-20T09:00+08','2027-12-20T12:00+08',10)
                """.formatted(productId));
    }

    private long insertLift() throws SQLException {
        execute("INSERT INTO lift (campground_id,code,name) VALUES (%d,'L1','一号缆车')".formatted(campgroundId));
        return scalar("SELECT lift_id FROM lift WHERE code='L1'");
    }

    private void insertLiftSlot(long liftId) throws SQLException {
        execute("""
                INSERT INTO lift_slot (lift_id,start_at,end_at,capacity)
                VALUES (%d,'2027-12-20T09:00+08','2027-12-20T10:00+08',20)
                """.formatted(liftId));
    }

    private void insertToken(String hash, String status, int validDirection) throws SQLException {
        String from = validDirection > 0 ? "now()" : "now()";
        String until = validDirection > 0 ? "now()+interval '1 hour'" : "now()-interval '1 hour'";
        execute("INSERT INTO verification_token (order_item_id,token_hash,status,valid_from,valid_until) VALUES (%d,'%s','%s',%s,%s)"
                .formatted(orderItemId, hash, status, from, until));
    }

    private String eventSql(long tokenId, String result, String key) {
        return "INSERT INTO verification_event (token_id,result,operator_id,idempotency_key,request_fingerprint) "
                + "VALUES (%d,'%s',%d,'%s','fp-%s')".formatted(tokenId, result, userId, key, key);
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
}
