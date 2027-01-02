package edu.sysu.snowfield.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import edu.sysu.snowfield.identity.application.AccessTokenPort;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** 50 位顾客通过真实 HTTP 接口抢同一间木屋，验证冲突响应及失败事务回滚。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RoomRaceWebIT {
    private static final int CUSTOMERS = 50;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private AccessTokenPort tokens;

    private record Attempt(long user, int status, String error, String orderId, long nanos) {}

    // 并发时序会变，每轮使用新的营地、房间和顾客，分别检查响应与数据库。
    @RepeatedTest(3)
    void onlyOneCustomerCanBookTheSameCabin() throws Exception {
        JdbcTemplate db = new JdbcTemplate(dataSource);
        assertThat(db.queryForObject("SELECT current_database()", String.class)).isEqualTo("snowfield_test");
        // 按本轮营地隔离数据，不清空已有表。测试令牌提前签发，计时不包含注册和准备阶段。
        String run = UUID.randomUUID().toString().replace("-", "");
        LocalDate day = LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(7);
        long camp = db.queryForObject("""
                INSERT INTO campground(code,name,timezone,currency)
                VALUES (?, '抢房测试', 'Asia/Shanghai', 'CNY') RETURNING campground_id
                """, Long.class, run);
        long room = createCabin(db, camp, day);
        List<Long> users = db.queryForList("""
                INSERT INTO app_user(email,password_hash,display_name)
                SELECT ? || '-' || n || '@example.com','x','顾客' || n FROM generate_series(1, ?) AS n
                RETURNING user_id
                """, Long.class, run, CUSTOMERS);
        assertThat(users).hasSize(CUSTOMERS).doesNotHaveDuplicates();
        String body = JSON.writeValueAsString(Map.of(
                "expectedTotal", "1280.00",
                "contact", Map.of("name", "抢房测试", "phone", "13800000000"),
                "lodgingSelections", List.of(Map.of(
                        "resourceUnitId", Long.toString(room), "stayMode", "OVERNIGHT", "guestCount", 2,
                        "startAt", day + "T15:00:00+08:00", "endAt", day.plusDays(1) + "T11:00:00+08:00"))));

        List<Attempt> results = race(users, body);
        var wins = results.stream().filter(a -> a.status() == 201).toList();
        var conflicts = results.stream().filter(a -> a.status() == 409 && "BOOKING_CONFLICT".equals(a.error())).toList();
        var unexpected = new ArrayList<>(results);
        unexpected.removeAll(wins);
        unexpected.removeAll(conflicts);
        System.out.printf("ROOM_RACE customers=%d created=%d booking_conflicts=%d unexpected=%d%n",
                results.size(), wins.size(), conflicts.size(), unexpected.size());
        assertThat(wins).hasSize(1);
        verifyDatabase(db, camp, room, day, wins.getFirst());
        assertThat(unexpected).isEmpty();
        assertThat(conflicts).hasSize(CUSTOMERS - 1);
    }

    private long createCabin(JdbcTemplate db, long camp, LocalDate day) {
        long type = db.queryForObject("""
                INSERT INTO resource_type(campground_id,code,name,kind,base_capacity,base_price)
                VALUES (?,'CABIN','木屋','CABIN',4,1280) RETURNING resource_type_id
                """, Long.class, camp);
        db.update("INSERT INTO resource_type_stay_mode VALUES (?, 'OVERNIGHT')", type);
        long room = db.queryForObject("""
                INSERT INTO resource_unit(resource_type_id,code,name,capacity)
                VALUES (?,'LAST-01','最后一间木屋',4) RETURNING resource_unit_id
                """, Long.class, type);
        db.update("""
                INSERT INTO resource_open_rule(resource_unit_id,valid_from,valid_to,weekday,open_time,close_time)
                VALUES (?,?,?,?,'00:00','23:59')
                """, room, day, day, day.getDayOfWeek().getValue());
        return room;
    }

    private List<Attempt> race(List<Long> users, String body) throws Exception {
        var ready = new CountDownLatch(CUSTOMERS);
        var start = new CountDownLatch(1);
        var tasks = new ArrayList<Future<Attempt>>();
        var results = new ArrayList<Attempt>();
        URI url = URI.create("http://127.0.0.1:" + port + "/api/v1/orders");
        try (var http = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                     .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();
             var pool = Executors.newFixedThreadPool(CUSTOMERS)) {
            try {
                for (long user : users) {
                    var request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(60))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + tokens.issue(user, Set.of("CUSTOMER")).accessToken())
                            .header("Idempotency-Key", "race-" + user)
                            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                    tasks.add(pool.submit(() -> {
                        ready.countDown();
                        start.await();
                        long sent = System.nanoTime();
                        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
                        long elapsed = System.nanoTime() - sent;
                        var json = JSON.readTree(response.body());
                        return new Attempt(user, response.statusCode(), json.at("/error/code").asText(),
                                json.at("/data/id").asText(), elapsed);
                    }));
                }
                assertThat(ready.await(20, TimeUnit.SECONDS)).as("全部请求已就绪").isTrue();
                long began = System.nanoTime();
                start.countDown();
                for (var task : tasks) results.add(task.get(75, TimeUnit.SECONDS));
                double seconds = (System.nanoTime() - began) / 1e9;
                var times = results.stream().mapToDouble(a -> a.nanos() / 1e6).sorted().toArray();
                System.out.printf(Locale.ROOT, "ROOM_RACE elapsed_s=%.3f avg_ms=%.2f p95_ms=%.2f requests_per_s=%.2f%n",
                        seconds, java.util.Arrays.stream(times).average().orElseThrow(),
                        times[(int) Math.ceil(times.length * 0.95) - 1], results.size() / seconds);
            } finally {
                pool.shutdownNow();
            }
        }
        return results;
    }

    private void verifyDatabase(JdbcTemplate db, long camp, long room, LocalDate day, Attempt winner) {
        // 分别计数，不让内连接掩盖缺少明细或占用的残留订单。
        var counts = db.queryForMap("""
                WITH orders AS (SELECT order_id FROM customer_order WHERE campground_id=?),
                     items AS (SELECT order_item_id FROM order_item JOIN orders USING(order_id))
                SELECT (SELECT count(*) FROM orders) AS orders,
                       (SELECT count(*) FROM items) AS items,
                       (SELECT count(*) FROM price_snapshot_line JOIN items USING(order_item_id)) AS snapshots,
                       (SELECT count(*) FROM lodging_reservation WHERE resource_unit_id=?) AS reservations
                """, camp, room);
        System.out.println("ROOM_RACE " + counts);
        assertThat(counts).hasSize(4);
        assertThat(counts.values()).containsOnly(1L);
        Long matches = db.queryForObject("""
                SELECT count(*) FROM customer_order o
                JOIN order_item i USING(order_id)
                JOIN lodging_reservation r USING(order_item_id)
                JOIN price_snapshot_line p USING(order_item_id)
                WHERE o.campground_id=? AND o.user_id=? AND o.order_id=? AND o.create_idempotency_key=?
                  AND o.status='PENDING_PAYMENT' AND i.status='HELD' AND r.occupancy_status='HELD'
                  AND r.resource_unit_id=? AND r.stay_mode='OVERNIGHT'
                  AND r.stay_period=tstzrange(?::timestamptz,?::timestamptz,'[)')
                  AND p.service_date=? AND p.amount=1280 AND o.total_amount=p.amount
                """, Long.class, camp, winner.user(), Long.parseLong(winner.orderId()), "race-" + winner.user(),
                room, day + "T15:00:00+08:00", day.plusDays(1) + "T11:00:00+08:00", day);
        assertThat(matches).as("唯一的订单、占用及价格快照对应成功的顾客").isOne();
    }
}
