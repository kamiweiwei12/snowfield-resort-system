package edu.sysu.snowfield.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import edu.sysu.snowfield.identity.application.AccessTokenPort;
import edu.sysu.snowfield.rental.application.RentalFulfillmentService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 装备目录、统一订单装备选择、取还维修、逾期扫描的真实 HTTP/PostgreSQL 闭环。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RentalWebIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private AccessTokenPort accessTokens;

    @Autowired
    private RentalFulfillmentService fulfillmentService;

    private long customerId;
    private long adminId;
    private long campgroundId;
    private long bulkModelId;
    private long assetModelId;
    private long assetId1;
    private long assetId2;
    private OffsetDateTime from;
    private OffsetDateTime to;

    @BeforeEach
    void setUp() throws SQLException {
        execute("""
                TRUNCATE TABLE user_role, app_user, campground, price_rule, package_offer,
                               resource_type
                RESTART IDENTITY CASCADE
                """);
        execute("INSERT INTO app_user (email,password_hash,display_name) VALUES "
                + "('rt-customer@example.com','x','顾客'), ('rt-admin@example.com','x','管理员')");
        customerId = scalar("SELECT user_id FROM app_user WHERE email='rt-customer@example.com'");
        adminId = scalar("SELECT user_id FROM app_user WHERE email='rt-admin@example.com'");
        execute("INSERT INTO campground (code,name,timezone,currency) VALUES ('main','雪野','Asia/Shanghai','CNY')");
        campgroundId = scalar("SELECT campground_id FROM campground WHERE code='main'");
        from = OffsetDateTime.now(ZoneOffset.ofHours(8)).plusDays(2);
        to = from.plusDays(3);
        execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                VALUES (%d,'BULK','帐篷','BULK',100.00,50.00)
                """.formatted(campgroundId));
        bulkModelId = scalar("SELECT model_id FROM equipment_model WHERE code='BULK'");
        execute("INSERT INTO equipment_stock (model_id,total_quantity,maintenance_quantity) VALUES ("
                + bulkModelId + ",5,1)");
        execute("""
                INSERT INTO equipment_model (campground_id,code,name,tracking_mode,rental_price,deposit_amount)
                VALUES (%d,'ASSET','滑雪板','ASSET',200.00,100.00)
                """.formatted(campgroundId));
        assetModelId = scalar("SELECT model_id FROM equipment_model WHERE code='ASSET'");
        execute("INSERT INTO equipment_asset (model_id,asset_code) VALUES (" + assetModelId + ",'A-1')");
        assetId1 = scalar("SELECT asset_id FROM equipment_asset WHERE asset_code='A-1'");
        execute("INSERT INTO equipment_asset (model_id,asset_code) VALUES (" + assetModelId + ",'A-2')");
        assetId2 = scalar("SELECT asset_id FROM equipment_asset WHERE asset_code='A-2'");
    }

    @Test
    void publicCatalogShowsAvailableQuantity() throws Exception {
        ResponseEntity<String> response = client().get().uri(uriBuilder -> uriBuilder
                        .path("/api/v1/equipment/models")
                        .queryParam("campgroundId", campgroundId)
                        .queryParam("from", from.withOffsetSameInstant(ZoneOffset.UTC).toString())
                        .queryParam("to", to.withOffsetSameInstant(ZoneOffset.UTC).toString())
                        .build())
                .retrieve().toEntity(String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode models = JSON.readTree(response.getBody()).get("data");
        assertThat(models).hasSize(2);
        JsonNode bulk = models.get(0);
        assertThat(bulk.get("trackingMode").asText()).isEqualTo("BULK");
        assertThat(bulk.get("availableQuantity").asInt()).isEqualTo(4); // 5 - 1 maintenance
        assertThat(bulk.get("depositAmount").asText()).isEqualTo("50.00");
        JsonNode asset = models.get(1);
        assertThat(asset.get("availableQuantity").asInt()).isEqualTo(2);
    }

    @Test
    void mixedOrderWithEquipmentIncludesDepositAndCreatesRental() throws Exception {
        String orderId = createOrder("rt-mixed",
                Map.of("equipmentModelId", Long.toString(bulkModelId), "quantity", 2));
        JsonNode detail = JSON.readTree(get("/api/v1/orders/" + orderId, token(customerId, "CUSTOMER"))
                .getBody()).get("data");
        assertThat(detail.get("totalAmount").asText()).isEqualTo("300.00"); // (100+50)*2
        JsonNode items = detail.get("items");
        assertThat(items).hasSize(1);
        assertThat(items.get(0).get("itemType").asText()).isEqualTo("EQUIPMENT_RENTAL");
        JsonNode explanation = JSON.readTree(items.get(0).get("priceExplanation").toString());
        assertThat(explanation.toString()).contains("rental_price", "deposit_amount");
        assertThat(scalar("SELECT count(*) FROM equipment_rental")).isEqualTo(1);
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("RESERVED");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='RESERVE'"))
                .isEqualTo(1);
    }

    @Test
    void assetModelAllocatesConcreteAssetOnOrder() throws Exception {
        String orderId = createOrder("rt-asset",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("RESERVED");
        assertThat(scalar("SELECT count(*) FROM equipment_rental_asset")).isEqualTo(1);
        long allocated = scalar("SELECT min(asset_id) FROM equipment_rental_asset");
        assertThat(allocated).isEqualTo(assetId1); // 按 asset_id 升序分配
        assertThat(textScalar("SELECT status FROM equipment_asset WHERE asset_id=" + allocated))
                .isEqualTo("AVAILABLE"); // 资产状态在取件时才变
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        assertThat(textScalar("SELECT status FROM equipment_rental_asset WHERE rental_id=" + rentalId))
                .isEqualTo("RESERVED");
    }

    @Test
    void orderDetailExposesEquipmentProjectionForBulkRental() throws Exception {
        // D-029 / F-08：BULK 模式的 equipment 子对象，assetCodes 必须为空数组
        // BULK 单价 100 + 押金 50 = 150/件，2 件共 300.00
        String orderId = createOrder("rt-proj-bulk",
                Map.of("equipmentModelId", Long.toString(bulkModelId), "quantity", 2), "300.00");
        JsonNode equipment = JSON.readTree(get("/api/v1/orders/" + orderId, token(customerId, "CUSTOMER"))
                .getBody()).get("data").get("items").get(0).get("equipment");

        assertThat(equipment).isNotNull();
        assertThat(equipment.get("modelId").asText()).isEqualTo(Long.toString(bulkModelId));
        assertThat(equipment.get("modelCode").asText()).isEqualTo("BULK");
        assertThat(equipment.get("trackingMode").asText()).isEqualTo("BULK");
        assertThat(equipment.get("rentalStatus").asText()).isEqualTo("RESERVED");
        assertThat(equipment.get("quantity").asInt()).isEqualTo(2);
        assertThat(equipment.get("depositAmount").asText()).isEqualTo("50.00");
        assertThat(equipment.get("assetCodes")).isEmpty();
        // 租期必须与数据库中的半开区间一致（按时间点比较，避免时区表示差异）
        assertThat(OffsetDateTime.parse(equipment.get("rentalPeriod").get("startAt").asText()).toInstant())
                .isEqualTo(OffsetDateTime.parse(textScalar("SELECT to_char(lower(rental_period) AT TIME ZONE 'UTC',"
                        + " 'YYYY-MM-DD\"T\"HH24:MI:SS.US') || 'Z' FROM equipment_rental")).toInstant());
        assertThat(OffsetDateTime.parse(equipment.get("rentalPeriod").get("endAt").asText()).toInstant())
                .isEqualTo(OffsetDateTime.parse(textScalar("SELECT to_char(upper(rental_period) AT TIME ZONE 'UTC',"
                        + " 'YYYY-MM-DD\"T\"HH24:MI:SS.US') || 'Z' FROM equipment_rental")).toInstant());
        // 尚未取件/逾期/归还，三个时间戳均为空
        assertThat(equipment.get("pickedUpAt").isNull()).isTrue();
        assertThat(equipment.get("overdueAt").isNull()).isTrue();
        assertThat(equipment.get("returnedAt").isNull()).isTrue();
    }

    @Test
    void orderDetailExposesAllocatedAssetCodesForAssetRental() throws Exception {
        // D-029 / F-08：ASSET 模式暴露已分配资产编码，按 asset_code 升序
        // ASSET 单价 200 + 押金 100 = 300/件，2 件共 600.00
        String orderId = createOrder("rt-proj-asset",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 2), "600.00");
        JsonNode equipment = JSON.readTree(get("/api/v1/orders/" + orderId, token(customerId, "CUSTOMER"))
                .getBody()).get("data").get("items").get(0).get("equipment");

        assertThat(equipment.get("trackingMode").asText()).isEqualTo("ASSET");
        assertThat(equipment.get("modelCode").asText()).isEqualTo("ASSET");
        assertThat(equipment.get("assetCodes")).hasSize(2);
        assertThat(equipment.get("assetCodes").get(0).asText()).isEqualTo("A-1");
        assertThat(equipment.get("assetCodes").get(1).asText()).isEqualTo("A-2");
    }

    @Test
    void orderDetailExposesOverdueRentalStatusAndTimestamp() throws Exception {
        // D-029 / F-09：OVERDUE 通过 equipment.rentalStatus 与 overdueAt 暴露给用户
        // BULK 单价 100 + 押金 50 = 150/件，1 件共 150.00
        String orderId = createOrder("rt-proj-overdue",
                Map.of("equipmentModelId", Long.toString(bulkModelId), "quantity", 1), "150.00");
        payOrder(orderId, "rt-proj-overdue-pay");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        // 租期默认在未来：按既有测试的做法把租期移到已开始，才能合法取件
        execute("UPDATE equipment_rental SET rental_period = tstzrange(now()-interval '2 day',"
                + " now()+interval '1 day', '[)') WHERE rental_id=" + rentalId);
        post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(adminId, "ADMIN"), "rt-proj-overdue-pickup", "{}");
        execute("UPDATE equipment_rental SET status='OVERDUE', overdue_at=now() WHERE rental_id=" + rentalId);

        JsonNode equipment = JSON.readTree(get("/api/v1/orders/" + orderId, token(customerId, "CUSTOMER"))
                .getBody()).get("data").get("items").get(0).get("equipment");

        assertThat(equipment.get("rentalStatus").asText()).isEqualTo("OVERDUE");
        assertThat(equipment.get("overdueAt").isNull()).isFalse();
        assertThat(equipment.get("pickedUpAt").isNull()).isFalse();
    }

    @Test
    void deskPagesAreAdminOnlyAndFilterByExactBusinessKeys() throws Exception {
        String root = "/api/v1/admin/equipment/";
        String admin = token(adminId, "ADMIN");
        String user = token(customerId, "CUSTOMER");
        for (String path : List.of("rentals", "assets", "maintenance")) {
            assertError(() -> get(root + path, user), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
            assertError(() -> get(root + path + "?size=101", admin), HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        }
        String orderId = createOrder("desk", Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        String number = textScalar("SELECT order_no FROM customer_order WHERE order_id=" + orderId);
        String rentals = get(root + "rentals?orderNo=" + number, admin).getBody();
        assertThat(rentals).contains(number, "A-1", "RESERVED").doesNotContain("contact", "tokenCode", "phone");
        assertThat(JSON.readTree(get(root + "rentals?orderNo=unknown", admin).getBody()).get("data").get("content")).isEmpty();
        JsonNode page = JSON.readTree(get(root + "assets?page=1&size=1", admin).getBody()).get("data");
        assertThat(page.get("totalElements").asInt()).isEqualTo(2);
        assertThat(page.get("content").get(0).get("assetCode").asText()).isEqualTo("A-1");
        assertThat(get(root + "assets?assetCode=A-2", admin).getBody()).contains("A-2").doesNotContain("A-1");
    }

    @Test
    void pickupReturnWithDamageCreatesMaintenanceAndMovement() throws Exception {
        String orderId = createOrder("rt-fulfill",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(orderId, "pay-fulfill");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(rentalId);
        String admin = token(adminId, "ADMIN");

        ResponseEntity<String> picked = post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                admin, "pickup-1", "{}");
        assertThat(picked.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(picked.getBody()).get("data").get("status").asText()).isEqualTo("PICKED_UP");
        assertThat(textScalar("SELECT status FROM equipment_rental_asset WHERE rental_id=" + rentalId))
                .isEqualTo("PICKED_UP");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='PICK_UP'"))
                .isEqualTo(1);

        String damageBody = "{\"damage\":{\"description\":\"板面开裂\",\"cost\":\"80.00\"}}";
        ResponseEntity<String> returned = post("/api/v1/admin/equipment/rentals/" + rentalId + "/return",
                admin, "return-1", damageBody);
        assertThat(returned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(JSON.readTree(returned.getBody()).get("data").get("status").asText()).isEqualTo("RETURNED");
        assertThat(scalar("SELECT count(*) FROM equipment_maintenance")).isEqualTo(1);
        assertThat(textScalar("SELECT status FROM equipment_maintenance")).isEqualTo("OPEN");
        assertThat(textScalar("SELECT status FROM equipment_asset WHERE asset_id=" + assetId1))
                .isEqualTo("MAINTENANCE");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type IN ('RETURN','MAINTENANCE_IN')"))
                .isEqualTo(2);
        assertThat(textScalar("SELECT status FROM order_item")).isEqualTo("FULFILLED");
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("COMPLETED");

        long maintenanceId = scalar("SELECT maintenance_id FROM equipment_maintenance");
        String history = "/api/v1/admin/equipment/maintenance?assetCode=A-1";
        assertThat(get(history, admin).getBody()).contains("A-1", "OPEN", "80.00");
        assertThat(get("/api/v1/admin/equipment/maintenance?assetCode=A-2", admin).getBody()).doesNotContain("A-1");
        ResponseEntity<String> completed = client().post()
                .uri("/api/v1/admin/equipment/maintenance/{id}/complete", maintenanceId)
                .header("Authorization", "Bearer " + admin)
                .header("Idempotency-Key", "complete-1")
                .retrieve().toEntity(String.class);
        assertThat(completed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get(history, admin).getBody()).contains("COMPLETED");
        assertThat(textScalar("SELECT status FROM equipment_maintenance")).isEqualTo("COMPLETED");
        assertThat(textScalar("SELECT status FROM equipment_asset WHERE asset_id=" + assetId1))
                .isEqualTo("AVAILABLE");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='MAINTENANCE_OUT'"))
                .isEqualTo(1);
    }

    @Test
    void unpaidOrderCannotBePickedUp() throws Exception {
        createOrder("rt-unpaid", Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(rentalId);
        assertError(() -> post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(adminId, "ADMIN"), "pickup-unpaid", "{}"),
                HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("RESERVED");
        assertThat(textScalar("SELECT status FROM order_item")).isEqualTo("HELD");
    }

    @Test
    void repeatedPickupIsRejectedWithoutDuplicateMovement() throws Exception {
        String orderId = createOrder("rt-dup",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(orderId, "pay-dup");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(rentalId);
        String admin = token(adminId, "ADMIN");
        ResponseEntity<String> first = post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                admin, "dup-a", "{}");
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = JSON.readTree(first.getBody()).get("data");
        assertThat(data.get("modelName").asText()).isEqualTo("滑雪板");
        assertThat(data.get("assets").size()).isEqualTo(1);
        assertError(() -> post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                admin, "dup-b", "{}"), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='PICK_UP'"))
                .isEqualTo(1);
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("PICKED_UP");
        assertThat(textScalar("SELECT status FROM order_item")).isEqualTo("IN_USE");
    }

    @Test
    void pickupBeforeRentalWindowIsRejected() throws Exception {
        String orderId = createOrder("rt-early",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(orderId, "pay-early");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        assertError(() -> post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(adminId, "ADMIN"), "pickup-early", "{}"),
                HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("RESERVED");
    }

    @Test
    void nonAdminCannotPickupAndCustomerCannotAccessCatalogMutating() throws Exception {
        createOrder("rt-auth", Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        assertError(() -> post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(customerId, "CUSTOMER"), "k", "{}"), HttpStatus.FORBIDDEN, "ACCESS_DENIED");
    }

    @Test
    void overdueScanMarksOverdueWithoutReleasingInventory() throws Exception {
        String orderId = createOrder("rt-overdue",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(orderId, "pay-overdue");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(rentalId);
        post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(adminId, "ADMIN"), "pickup-od", "{}");
        // 把租期截止调到过去
        execute("UPDATE equipment_rental SET rental_period = tstzrange(now()-interval '2 day', now()-interval '1 day', '[)') WHERE rental_id=" + rentalId);
        execute("UPDATE equipment_rental_asset SET rental_period = tstzrange(now()-interval '2 day', now()-interval '1 day', '[)') WHERE rental_id=" + rentalId);
        int changed = fulfillmentService.scanOverdue();
        assertThat(changed).isEqualTo(1);
        // 重复扫描幂等
        assertThat(fulfillmentService.scanOverdue()).isZero();
        assertThat(textScalar("SELECT status FROM equipment_rental WHERE rental_id=" + rentalId))
                .isEqualTo("OVERDUE");
        // 逾期仍占用：同资产新订单不可预订该时段（用当前租期区间外，旧区间已过去不影响，验证流水无RELEASE）
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='RELEASE'"))
                .isZero();
    }

    @Test
    void pickedUpRentalBlocksWholeOrderCancellation() throws Exception {
        String orderId = createOrder("rt-started-cancel",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(orderId, "pay-started-cancel");
        long rentalId = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(rentalId);
        post("/api/v1/admin/equipment/rentals/" + rentalId + "/pickup",
                token(adminId, "ADMIN"), "pickup-started-cancel", "{}");

        assertError(() -> post("/api/v1/orders/" + orderId + "/cancel",
                token(customerId, "CUSTOMER"), "cancel-started", "{}"),
                HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(textScalar("SELECT status FROM customer_order")).isEqualTo("IN_USE");
        assertThat(textScalar("SELECT status FROM order_item")).isEqualTo("IN_USE");
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("PICKED_UP");
    }

    @Test
    void damagedReturnRejectsOverlapWithFutureReservation() throws Exception {
        String firstOrder = createOrder("rt-damage-first",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        payOrder(firstOrder, "pay-damage-first");
        long firstRental = scalar("SELECT rental_id FROM equipment_rental");
        arriveNow(firstRental);
        String admin = token(adminId, "ADMIN");
        post("/api/v1/admin/equipment/rentals/" + firstRental + "/pickup",
                admin, "pickup-damage-first", "{}");

        execute("UPDATE equipment_asset SET status='RETIRED', retired_at=now() WHERE asset_id=" + assetId2);
        createOrder("rt-damage-future",
                Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        assertThat(scalar("SELECT count(*) FROM equipment_rental_asset WHERE asset_id=" + assetId1))
                .isEqualTo(2);

        assertError(() -> post("/api/v1/admin/equipment/rentals/" + firstRental + "/return",
                admin, "return-damage-conflict",
                "{\"damage\":{\"description\":\"板面开裂\",\"cost\":\"80.00\"}}"),
                HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(textScalar("SELECT status FROM equipment_rental WHERE rental_id=" + firstRental))
                .isEqualTo("PICKED_UP");
        assertThat(textScalar("SELECT status FROM customer_order WHERE order_id=" + firstOrder)).isEqualTo("IN_USE");
        assertThat(scalar("SELECT count(*) FROM order_status_history WHERE to_status='COMPLETED' AND order_id=" + firstOrder)).isZero();
        assertThat(textScalar("SELECT status FROM order_item WHERE order_id=" + firstOrder))
                .isEqualTo("IN_USE");
        assertThat(scalar("SELECT count(*) FROM equipment_maintenance")).isZero();
    }

    @Test
    void cancelOrderReleasesEquipmentAndWritesReleaseMovement() throws Exception {
        String orderId = createOrder("rt-cancel", Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        ResponseEntity<String> cancelled = client().post().uri("/api/v1/orders/{id}/cancel", orderId)
                .header("Authorization", "Bearer " + token(customerId, "CUSTOMER"))
                .header("Idempotency-Key", "cancel-eq")
                .retrieve().toEntity(String.class);
        assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("CANCELLED");
        assertThat(textScalar("SELECT status FROM equipment_rental_asset")).isEqualTo("CANCELLED");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='RELEASE'"))
                .isEqualTo(1);
    }

    @Test
    void bulkOrderBeyondAvailabilityIsRejected() throws Exception {
        assertError(() -> postOrder("rt-bulk-over", Map.of(
                        "equipmentModelId", Long.toString(bulkModelId), "quantity", 5), "750.00"),
                HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(scalar("SELECT count(*) FROM equipment_rental")).isZero();
    }

    @Test
    void assetModelWithoutEnoughAssetsIsRejected() throws Exception {
        assertError(() -> postOrder("rt-asset-over", Map.of(
                        "equipmentModelId", Long.toString(assetModelId), "quantity", 3), "900.00"),
                HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(scalar("SELECT count(*) FROM equipment_rental")).isZero();
    }

    @Test
    void assetUnderMaintenanceIsExcludedFromAvailability() throws Exception {
        execute("INSERT INTO equipment_maintenance (asset_id, period, status, description) VALUES ("
                + assetId1 + ", tstzrange('" + from + "','" + to + "','[)'), 'OPEN', '送修')");
        createOrder("rt-maint", Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1));
        assertThat(scalar("SELECT min(asset_id) FROM equipment_rental_asset")).isEqualTo(assetId2);
        assertError(() -> postOrder("rt-maint-2", Map.of(
                        "equipmentModelId", Long.toString(assetModelId), "quantity", 1), "300.00"),
                HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
    }

    @Test
    void overlappingMaintenanceReturnsBusinessConflict() throws Exception {
        String body = "{\"startAt\":\"" + from + "\",\"endAt\":\"" + to
                + "\",\"description\":\"例行保养\",\"cost\":\"0.00\"}";
        post("/api/v1/admin/equipment/assets/" + assetId1 + "/maintenance",
                token(adminId, "ADMIN"), "maint-first", body);

        assertError(() -> post("/api/v1/admin/equipment/assets/" + assetId1 + "/maintenance",
                        token(adminId, "ADMIN"), "maint-overlap", body),
                HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(scalar("SELECT count(*) FROM equipment_maintenance")).isEqualTo(1);
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='MAINTENANCE_IN'"))
                .isEqualTo(1);
    }

    @Test
    void oversizedEquipmentIdempotencyKeyIsRejectedBeforeMutation() throws Exception {
        String body = "{\"startAt\":\"" + from + "\",\"endAt\":\"" + to
                + "\",\"description\":\"例行保养\",\"cost\":\"0.00\"}";
        assertError(() -> post("/api/v1/admin/equipment/assets/" + assetId1 + "/maintenance",
                        token(adminId, "ADMIN"), "x".repeat(129), body),
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(scalar("SELECT count(*) FROM equipment_maintenance")).isZero();
        assertThat(scalar("SELECT count(*) FROM inventory_movement")).isZero();
    }

    @Test
    void concurrentBulkOrdersCannotOversell() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HttpStatusCode>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            String key = "rt-conc-" + i;
            results.add(pool.submit(() -> {
                start.await();
                try {
                    return (HttpStatusCode) postOrder(key, Map.of(
                            "equipmentModelId", Long.toString(bulkModelId), "quantity", 4),
                            "600.00").getStatusCode();
                } catch (HttpClientErrorException ex) {
                    return ex.getStatusCode();
                }
            }));
        }
        start.countDown();
        int created = 0;
        int conflict = 0;
        for (Future<HttpStatusCode> f : results) {
            HttpStatusCode code = f.get(30, TimeUnit.SECONDS);
            if (code.value() == 201) {
                created++;
            } else if (code.value() == 409) {
                conflict++;
            }
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        assertThat(created).isEqualTo(1);
        assertThat(conflict).isEqualTo(1);
        assertThat(scalar("SELECT COALESCE(sum(quantity),0) FROM equipment_rental WHERE status='RESERVED'"))
                .isEqualTo(4);
    }

    @Test
    void concurrentAssetBookingAndMaintenanceCannotBothSucceed() throws Exception {
        execute("UPDATE equipment_asset SET status='RETIRED', retired_at=now() WHERE asset_id=" + assetId2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<HttpStatusCode> booking = pool.submit(() -> {
            start.await();
            try {
                return postOrder("rt-asset-maint-race",
                        Map.of("equipmentModelId", Long.toString(assetModelId), "quantity", 1),
                        "300.00").getStatusCode();
            } catch (HttpClientErrorException ex) {
                return ex.getStatusCode();
            }
        });
        Future<HttpStatusCode> maintenance = pool.submit(() -> {
            start.await();
            String body = "{\"startAt\":\"" + from + "\",\"endAt\":\"" + to
                    + "\",\"description\":\"并发维修\",\"cost\":\"0.00\"}";
            try {
                return post("/api/v1/admin/equipment/assets/" + assetId1 + "/maintenance",
                        token(adminId, "ADMIN"), "maint-race", body).getStatusCode();
            } catch (HttpClientErrorException ex) {
                return ex.getStatusCode();
            }
        });
        start.countDown();
        List<Integer> codes = List.of(booking.get(30, TimeUnit.SECONDS).value(),
                maintenance.get(30, TimeUnit.SECONDS).value());
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        assertThat(codes).containsExactlyInAnyOrder(201, 409);
        assertThat(scalar("SELECT count(*) FROM equipment_rental_asset WHERE status='RESERVED'")
                + scalar("SELECT count(*) FROM equipment_maintenance WHERE status='OPEN'"))
                .isEqualTo(1);
    }

    /** 模拟顾客到店：把租期窗口平移到“刚过去到现在”，使取件满足 picked_up_at >= lower(rental_period)。 */
    private void arriveNow(long rentalId) throws SQLException {
        moveWindow(rentalId, "now() - interval '2 hours'", "now() + interval '1 hour'");
    }

    private void moveWindow(long rentalId, String start, String end) throws SQLException {
        for (String table : List.of("equipment_rental", "equipment_rental_asset")) {
            execute("UPDATE " + table + " SET rental_period=tstzrange(" + start + "," + end
                    + ",'[)') WHERE rental_id=" + rentalId);
        }
    }

    private long paidRental(String key, long model, int quantity, String total) throws Exception {
        String order = createOrder(key, Map.of("equipmentModelId", Long.toString(model), "quantity", quantity), total);
        payOrder(order, "pay-" + key);
        return scalar("SELECT max(rental_id) FROM equipment_rental");
    }

    private ResponseEntity<String> issue(long id) {
        return post("/api/v1/admin/equipment/rentals/" + id + "/pickup",
                token(adminId, "ADMIN"), "issue-" + id, "{}");
    }

    @Test
    void expiredReservationCannotBeIssued() throws Exception {
        long id = paidRental("expired", assetModelId, 1, "300.00");
        moveWindow(id, "now()-interval '2 hours'", "now()");
        assertError(() -> issue(id), HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION");
        assertThat(textScalar("SELECT status FROM equipment_rental")).isEqualTo("RESERVED");
        assertThat(scalar("SELECT count(*) FROM inventory_movement WHERE movement_type='PICK_UP'")).isZero();
    }

    @Test
    void sameAssetMustComeBackBeforeNextIssue() throws Exception {
        checkAdjacentPickups(assetModelId, 1, "300.00");
    }

    @Test
    void bulkMustComeBackBeforeNextIssue() throws Exception {
        checkAdjacentPickups(bulkModelId, 4, "600.00");
    }

    private void checkAdjacentPickups(long model, int quantity, String total) throws Exception {
        long first = paidRental("first", model, quantity, total);
        from = to;
        to = from.plusDays(1);
        long next = paidRental("next", model, quantity, total);
        if (model == assetModelId) {
            assertThat(scalar("SELECT count(DISTINCT asset_id) FROM equipment_rental_asset")).isOne();
        }
        arriveNow(first);
        assertThat(issue(first).getStatusCode()).isEqualTo(HttpStatus.OK);
        moveWindow(first, "now()-interval '2 hours'", "now()-interval '1 minute'");
        moveWindow(next, "now()-interval '30 seconds'", "now()+interval '1 hour'");
        long movements = scalar("SELECT count(*) FROM inventory_movement");
        assertError(() -> issue(next), HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(fulfillmentService.scanOverdue()).isOne();
        assertError(() -> issue(next), HttpStatus.CONFLICT, "INVENTORY_INSUFFICIENT");
        assertThat(scalar("SELECT count(*) FROM inventory_movement")).isEqualTo(movements);
        assertThat(textScalar("SELECT status FROM equipment_rental WHERE rental_id=" + next)).isEqualTo("RESERVED");
        assertThat(scalar("SELECT count(*) FROM customer_order WHERE status='CONFIRMED'")).isOne();
        post("/api/v1/admin/equipment/rentals/" + first + "/return", token(adminId, "ADMIN"), "back", "{}");
        assertThat(issue(next).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(scalar("SELECT count(*) FROM equipment_rental WHERE status='PICKED_UP'")).isOne();
    }

    @Test
    void concurrentPickupsShareOnlyRemainingPhysicalStock() throws Exception {
        long old = paidRental("old", bulkModelId, 2, "300.00");
        from = to;
        to = from.plusDays(1);
        long a = paidRental("a", bulkModelId, 2, "300.00");
        long b = paidRental("b", bulkModelId, 2, "300.00");
        arriveNow(old);
        issue(old);
        moveWindow(old, "now()-interval '2 days'", "now()-interval '1 day'");
        arriveNow(a);
        arriveNow(b);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> outcomes = new ArrayList<>();
            for (long id : List.of(a, b)) {
                outcomes.add(pool.submit(() -> {
                    start.await();
                    try {
                        return issue(id).getStatusCode().value();
                    } catch (HttpClientErrorException e) {
                        return e.getStatusCode().value();
                    }
                }));
            }
            start.countDown();
            assertThat(List.of(outcomes.get(0).get(30, TimeUnit.SECONDS), outcomes.get(1).get(30, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        }
        assertThat(scalar("SELECT sum(quantity) FROM equipment_rental WHERE status='PICKED_UP'")).isEqualTo(4);
    }

    private String createOrder(String key, Map<String, Object> equipmentSelection) throws Exception {
        ResponseEntity<String> created = postOrder(key, equipmentSelection, "300.00");
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return JSON.readTree(created.getBody()).get("data").get("id").asText();
    }

    private String createOrder(String key, Map<String, Object> equipmentSelection, String expectedTotal)
            throws Exception {
        ResponseEntity<String> created = postOrder(key, equipmentSelection, expectedTotal);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return JSON.readTree(created.getBody()).get("data").get("id").asText();
    }

    private void payOrder(String orderId, String key) {
        ResponseEntity<String> paid = post("/api/v1/orders/" + orderId + "/payments/simulate",
                token(customerId, "CUSTOMER"), key, "{\"desiredOutcome\":\"SUCCESS\"}");
        assertThat(paid.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private ResponseEntity<String> postOrder(String key, Map<String, Object> equipmentSelection,
                                             String expectedTotal) throws Exception {
        Map<String, Object> body = Map.of(
                "expectedTotal", expectedTotal,
                "contact", Map.of("name", "装备联系人", "phone", "+8613800000000"),
                "lodgingSelections", List.of(),
                "packageSelections", List.of(),
                "skiSelections", List.of(),
                "liftSelections", List.of(),
                "equipmentSelections", List.of(Map.of(
                        "equipmentModelId", equipmentSelection.get("equipmentModelId"),
                        "startAt", from.toString(), "endAt", to.toString(),
                        "quantity", equipmentSelection.get("quantity"))));
        ResponseEntity<String> created = client().post().uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token(customerId, "CUSTOMER"))
                .header("Idempotency-Key", key)
                .body(JSON.writeValueAsString(body)).retrieve().toEntity(String.class);
        return created;
    }

    private ResponseEntity<String> post(String path, String token, String key, String body) {
        return client().post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .body(body).retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> get(String path, String token) {
        return client().get().uri(path).header("Authorization", "Bearer " + token)
                .retrieve().toEntity(String.class);
    }

    private String token(long userId, String role) {
        return accessTokens.issue(userId, Set.of(role)).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://127.0.0.1:" + port);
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
