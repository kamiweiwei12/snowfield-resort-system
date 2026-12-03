package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** V10 装备结构、BULK 不变量、ASSET/维修排斥、流水不可变与并发的真实 PostgreSQL 反例。 */
class EquipmentConstraintIT extends AbstractPostgresIntegrationTest {

    private static final String P1 = "tstzrange('2027-12-20T09:00+08','2027-12-20T12:00+08','[)')";
    private static final String P_OVERLAP = "tstzrange('2027-12-20T11:00+08','2027-12-20T14:00+08','[)')";
    private static final String P_ADJACENT = "tstzrange('2027-12-20T12:00+08','2027-12-20T15:00+08','[)')";

    private long campgroundId;
    private long bulkModelId;
    private long assetModelId;
    private long orderId;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, price_rule, package_offer,
                               resource_type
                RESTART IDENTITY CASCADE
                """);
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        execute("INSERT INTO app_user (email,password_hash,display_name) VALUES ('eq@example.com','x','装备用户')");
        execute("""
                INSERT INTO customer_order
                  (order_no,user_id,campground_id,status,total_amount,create_idempotency_key,
                   create_request_fingerprint,expires_at)
                VALUES ('EQ-ORDER',(SELECT user_id FROM app_user WHERE email='eq@example.com'),
                        %d,'CONFIRMED',100.00,'eq-key','fp',now()+interval '15 min')
                """.formatted(campgroundId));
        orderId = scalar("SELECT order_id FROM customer_order WHERE order_no='EQ-ORDER'");
        bulkModelId = insertModel("B-MODEL", "BULK");
        assetModelId = insertModel("A-MODEL", "ASSET");
    }

    @Test
    void trackingModePriceStatusAndDepositAreClosed() {
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price)
                VALUES (%d,'BAD','错误','HYBRID',10.00)
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_model_tracking");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price)
                VALUES (%d,'BAD2','错误','BULK',-1.00)
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_model_rental_price");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                VALUES (%d,'BAD3','错误','BULK',10.00,-1.00)
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_model_deposit");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price,status)
                VALUES (%d,'BAD4','错误','BULK',10.00,'DELETED')
                """.formatted(campgroundId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_model_status");
    }

    @Test
    void bulkStockMaintenanceCannotExceedTotalOrBeNegative() throws SQLException {
        execute("INSERT INTO equipment_stock (model_id,total_quantity) VALUES (" + bulkModelId + ",10)");
        assertThatThrownBy(() -> execute("""
                UPDATE equipment_stock SET maintenance_quantity=11 WHERE model_id=%d
                """.formatted(bulkModelId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_stock_maintenance_le_total");
        assertThatThrownBy(() -> execute("""
                UPDATE equipment_stock SET maintenance_quantity=-1 WHERE model_id=%d
                """.formatted(bulkModelId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_stock_maintenance");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_stock (model_id,total_quantity) VALUES (%d,5)
                """.formatted(bulkModelId))).isInstanceOf(SQLException.class);
    }

    @Test
    void assetAndRentalEnumsAndQuantitiesAreClosed() throws SQLException {
        long assetId = insertAsset("EQ-A-1", assetModelId);
        assertThatThrownBy(() -> execute("""
                UPDATE equipment_asset SET status='GONE' WHERE asset_id=%d
                """.formatted(assetId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_asset_status");
        long rentalId = insertRental("RESERVED", P1);
        assertThatThrownBy(() -> execute("""
                UPDATE equipment_rental SET quantity=0 WHERE rental_id=%d
                """.formatted(rentalId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_rental_quantity");
        assertThatThrownBy(() -> execute("""
                UPDATE equipment_rental SET status='BOGUS' WHERE rental_id=%d
                """.formatted(rentalId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_rental_status");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status)
                VALUES (%d,%d,tstzrange('2027-12-20T11:00+08','2027-12-20T09:00+08','[)'),'RESERVED')
                """.formatted(rentalId, assetId))).isInstanceOf(SQLException.class);
        // 倒置区间由 PostgreSQL range 构造器在 CHECK 之前拒绝；用 isempty 显式验证非空约束。
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status)
                VALUES (%d,%d,'empty','RESERVED')
                """.formatted(rentalId, assetId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_rental_asset_period_nonempty");
    }

    @Test
    void assetCannotBeDoubleBookedInOverlappingActivePeriods() throws SQLException {
        long assetId = insertAsset("EQ-A-2", assetModelId);
        long r1 = insertRental("RESERVED", P1);
        long r2 = insertRental("RESERVED", P_OVERLAP);
        execute("INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status) "
                + "VALUES (" + r1 + "," + assetId + "," + P1 + ",'RESERVED')");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status)
                VALUES (%d,%d,%s,'RESERVED')
                """.formatted(r2, assetId, P_OVERLAP))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ex_rental_asset_no_overlap");
        // 接壤区间不算重叠。
        assertThatCode(() -> execute("""
                INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status)
                VALUES (%d,%d,%s,'RESERVED')
                """.formatted(r2, assetId, P_ADJACENT))).doesNotThrowAnyException();
    }

    @Test
    void terminalRentalDoesNotBlockLaterBooking() throws SQLException {
        long assetId = insertAsset("EQ-A-3", assetModelId);
        long cancelled = insertRental("CANCELLED", P1);
        long active = insertRental("RESERVED", P_OVERLAP);
        execute("INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status) "
                + "VALUES (" + cancelled + "," + assetId + "," + P1 + ",'CANCELLED')");
        // 终态不参与排斥，重叠的有效租期可以插入。
        assertThatCode(() -> execute("""
                INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status)
                VALUES (%d,%d,%s,'RESERVED')
                """.formatted(active, assetId, P_OVERLAP))).doesNotThrowAnyException();
    }

    @Test
    void maintenancePeriodCannotOverlapAnotherActiveMaintenance() throws SQLException {
        long assetId = insertAsset("EQ-A-4", assetModelId);
        execute("INSERT INTO equipment_maintenance (asset_id,period,status) VALUES ("
                + assetId + "," + P1 + ",'OPEN')");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_maintenance (asset_id,period,status)
                VALUES (%d,%s,'IN_PROGRESS')
                """.formatted(assetId, P_OVERLAP))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ex_equipment_maintenance_no_overlap");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_maintenance (asset_id,period,status,cost)
                VALUES (%d,tstzrange('2027-12-21T09:00+08','2027-12-21T12:00+08','[)'),'COMPLETED',-1.00)
                """.formatted(assetId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_maintenance_cost");
        assertThatThrownBy(() -> execute("""
                INSERT INTO equipment_maintenance (asset_id,period,status)
                VALUES (%d,tstzrange('2027-12-21T09:00+08','2027-12-21T12:00+08','[)'),'DONE')
                """.formatted(assetId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_equipment_maintenance_status");
    }

    @Test
    void inventoryMovementIsAppendOnlyAndForeignKeysRestrictDeletion() throws SQLException {
        long itemId = insertOrderItem();
        execute("""
                INSERT INTO inventory_movement (model_id,order_item_id,movement_type,quantity,note)
                VALUES (%d,%d,'RESERVE',1,'预留')
                """.formatted(bulkModelId, itemId));
        long movementId = scalar("SELECT movement_id FROM inventory_movement");
        assertThatThrownBy(() -> execute("""
                UPDATE inventory_movement SET quantity=2 WHERE movement_id=%d
                """.formatted(movementId))).isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute("""
                DELETE FROM inventory_movement WHERE movement_id=%d
                """.formatted(movementId))).isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute("DELETE FROM order_item WHERE order_item_id=" + itemId))
                .isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute("DELETE FROM equipment_model WHERE model_id=" + bulkModelId))
                .isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> execute("""
                INSERT INTO inventory_movement (model_id,movement_type,quantity)
                VALUES (%d,'BOGUS',1)
                """.formatted(bulkModelId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_inventory_movement_type");
    }

    @Test
    void packageComponentHasExactlyOneTargetAndClosedEnums() throws SQLException {
        long offerId = insertOffer();
        assertThatThrownBy(() -> execute("""
                INSERT INTO package_component
                  (package_offer_id,item_type,quantity,resource_type_id,equipment_model_id)
                VALUES (%d,'EQUIPMENT_RENTAL',1,1,%d)
                """.formatted(offerId, assetModelId))).isInstanceOf(SQLException.class)
                .hasMessageContaining("ck_package_component_single_target");
        assertThatThrownBy(() -> execute("""
                INSERT INTO package_component
                  (package_offer_id,item_type,quantity,equipment_model_id)
                VALUES (%d,'EQUIPMENT_RENTAL',1,%d)
                """.formatted(offerId, -1L))).isInstanceOf(SQLException.class);
        assertThatCode(() -> execute("""
                INSERT INTO package_component
                  (package_offer_id,item_type,quantity,equipment_model_id)
                VALUES (%d,'EQUIPMENT_RENTAL',1,%d)
                """.formatted(offerId, assetModelId))).doesNotThrowAnyException();
    }

    @Test
    void concurrentBookingOfSameAssetOnlyOneWins() throws SQLException, InterruptedException {
        long assetId = insertAsset("EQ-A-5", assetModelId);
        long r1 = insertRental("RESERVED", P1);
        long r2 = insertRental("RESERVED", P1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        for (long rentalId : new long[]{r1, r2}) {
            pool.submit(() -> {
                try {
                    start.await();
                    execute("INSERT INTO equipment_rental_asset (rental_id,asset_id,rental_period,status) "
                            + "VALUES (" + rentalId + "," + assetId + "," + P1 + ",'RESERVED')");
                    ok.incrementAndGet();
                } catch (SQLException ex) {
                    if (ex.getMessage().contains("ex_rental_asset_no_overlap")) {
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
        assertThat(scalar("SELECT count(*) FROM equipment_rental_asset WHERE asset_id=" + assetId)).isEqualTo(1);
    }

    private long insertModel(String code, String tracking) throws SQLException {
        execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price)
                VALUES (%d,'%s','%s型号','%s',100.00)
                """.formatted(campgroundId, code, tracking, tracking));
        return scalar("SELECT model_id FROM equipment_model WHERE code='" + code + "'");
    }

    private long insertAsset(String code, long modelId) throws SQLException {
        execute("INSERT INTO equipment_asset (model_id,asset_code) VALUES (" + modelId + ",'" + code + "')");
        return scalar("SELECT asset_id FROM equipment_asset WHERE asset_code='" + code + "'");
    }

    private long insertRental(String status, String period) throws SQLException {
        long itemId = insertOrderItem();
        execute("""
                INSERT INTO equipment_rental (order_item_id,model_id,rental_period,quantity,status)
                VALUES (%d,%d,%s,1,'%s')
                """.formatted(itemId, assetModelId, period, status));
        return scalar("SELECT rental_id FROM equipment_rental WHERE order_item_id=" + itemId);
    }

    private long insertOrderItem() throws SQLException {
        execute("""
                INSERT INTO order_item (order_id,item_type,item_name_snapshot,status,quantity,unit_price,subtotal)
                VALUES (%d,'EQUIPMENT_RENTAL','装备租赁','CONFIRMED',1,100.00,100.00)
                """.formatted(orderId));
        return scalar("SELECT max(order_item_id) FROM order_item");
    }

    private long insertOffer() throws SQLException {
        execute("""
                INSERT INTO package_offer
                  (campground_id,code,name,pricing_mode,pricing_value,valid_from,valid_to)
                VALUES (%d,'PK','套餐','FIXED_TOTAL',100.00,DATE '2027-01-01',DATE '2027-12-31')
                """.formatted(campgroundId));
        return scalar("SELECT package_offer_id FROM package_offer WHERE code='PK'");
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
}
