package edu.sysu.snowfield.booking.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 创建住宿订单的用例输入（booking 模块的 application 层输入模型，
 * 与 api 层 DTO 分离，保证 Controller 不把 HTTP DTO 直接透传进事务）。
 */
public record CreateLodgingOrderCommand(
        long userId,
        String idempotencyKey,
        Contact contact,
        String remark,
        List<LodgingLine> lodgings,
        List<SkiLine> skis,
        List<LiftLine> lifts,
        List<EquipmentLine> equipments,
        String expectedTotal, List<Bundle> packages) {

    public record Bundle(long offerId, List<Choice> choices) {}
    public record Choice(long componentId, String type, long targetId, int quantity,
                         OffsetDateTime start, OffsetDateTime end, Integer guests) {}

    public CreateLodgingOrderCommand(long userId, String key, Contact contact, String remark,
                                     List<LodgingLine> lodgings, List<SkiLine> skis, List<LiftLine> lifts,
                                     List<EquipmentLine> equipments, String expectedTotal) {
        this(userId, key, contact, remark, lodgings, skis, lifts, equipments, expectedTotal, List.of());
    }

    public CreateLodgingOrderCommand {
        if (contact != null) {
            contact = new Contact(trim(contact.name()), trim(contact.phone()));
        }
        remark = remark == null || remark.isBlank() ? null : remark.trim();
        lodgings = lodgings == null ? List.of() : List.copyOf(lodgings);
        skis = skis == null ? List.of() : List.copyOf(skis);
        lifts = lifts == null ? List.of() : List.copyOf(lifts);
        equipments = equipments == null ? List.of() : List.copyOf(equipments);
    }

    /** 兼容既有住宿用例的构造入口。 */
    public CreateLodgingOrderCommand(long userId, String idempotencyKey, Contact contact, String remark,
                                     List<LodgingLine> lodgings, String expectedTotal) {
        this(userId, idempotencyKey, contact, remark, lodgings, List.of(), List.of(), List.of(), expectedTotal);
    }

    /** 兼容 D-015 冬季用例的构造入口。 */
    public CreateLodgingOrderCommand(long userId, String idempotencyKey, Contact contact, String remark,
                                     List<LodgingLine> lodgings, List<SkiLine> skis, List<LiftLine> lifts,
                                     String expectedTotal) {
        this(userId, idempotencyKey, contact, remark, lodgings, skis, lifts, List.of(), expectedTotal);
    }

    CreateLodgingOrderCommand expanded() {
        if (packages.isEmpty()) return this;
        var rooms = new ArrayList<>(lodgings);
        var tickets = new ArrayList<>(skis);
        var gear = new ArrayList<>(equipments);
        for (Bundle bundle : packages) {
            for (Choice c : bundle.choices()) {
                switch (c.type()) {
                    case "LODGING" -> rooms.add(new LodgingLine(c.targetId(), "OVERNIGHT", c.start(), c.end(), c.guests()));
                    case "SKI_TICKET", "SKI_LESSON" -> tickets.add(new SkiLine(c.targetId(), c.quantity()));
                    case "EQUIPMENT_RENTAL" -> gear.add(new EquipmentLine(c.targetId(), c.start(), c.end(), c.quantity()));
                    default -> PackagePlan.require(false);
                }
            }
        }
        return new CreateLodgingOrderCommand(userId, idempotencyKey, contact, remark, rooms, tickets, lifts,
                gear, expectedTotal, packages);
    }

    public record Contact(String name, String phone) {
    }

    /** 一行住宿选择：对应 API 契约的 `LodgingSelection`（无 quantity，数量由数组长度表达）。 */
    public record LodgingLine(
            long resourceUnitId,
            String stayMode,
            java.time.OffsetDateTime startAt,
            java.time.OffsetDateTime endAt,
            int guestCount) {
    }

    public record SkiLine(long skiSessionId, int quantity) {
    }

    public record LiftLine(long liftSlotId, int quantity) {
    }

    /** 一行装备选择：客户端只选型号和租期，具体ASSET由服务端分配（D-025）。 */
    public record EquipmentLine(long equipmentModelId, java.time.OffsetDateTime startAt,
                                java.time.OffsetDateTime endAt, int quantity) {
    }

    /**
     * 规范化请求指纹：同键不同请求必须能被识别（契约：IDEMPOTENCY_CONFLICT）。
     *
     * <p>返回 **SHA-256 十六进制摘要（64 字符）**，而非原始拼接串：</p>
     * <ul>
     *   <li>`customer_order.create_request_fingerprint` 是 `varchar(128)`，多间房的原始拼接串会超长；</li>
     *   <li>摘要定长，且不把用户输入的原始内容散落到数据库列里。</li>
     * </ul>
     * <p>比较前先对行序排序，保证同一购物车的不同提交顺序得到相同指纹。</p>
     */
    public String fingerprint() {
        StringBuilder raw = new StringBuilder();
        raw.append("expectedTotal=").append(expectedTotal == null ? "" : expectedTotal).append('|');
        raw.append("contact=")
                .append(contact == null ? "" : contact.name()).append(':')
                .append(contact == null ? "" : contact.phone()).append('|');
        raw.append("remark=").append(remark == null ? "" : remark).append('|');
        List<String> lines = new ArrayList<>();
        for (LodgingLine line : lodgings) {
            lines.add(line.resourceUnitId() + ":" + line.stayMode() + ":"
                    + line.startAt() + ":" + line.endAt() + ":" + line.guestCount());
        }
        lines.sort(String::compareTo);
        // 住宿-only请求沿用D-010已发布格式，保证部署前订单仍可按同键重放。
        raw.append(String.join(",", lines));
        if (!packages.isEmpty()) {
            raw.append("|packages-v1|");
            packages.stream().map(bundle -> bundle.offerId() + ":" + bundle.choices().stream()
                    .map(Choice::toString).sorted().toList()).sorted().forEach(raw::append);
        }
        if (skis.isEmpty() && lifts.isEmpty()) {
            return sha256Hex(raw.toString());
        }
        raw.append("|winter-v1|skis=");
        lines.clear();
        for (SkiLine line : skis) {
            lines.add(line.skiSessionId() + ":" + line.quantity());
        }
        lines.sort(String::compareTo);
        raw.append(String.join(",", lines)).append('|');
        lines.clear();
        for (LiftLine line : lifts) {
            lines.add(line.liftSlotId() + ":" + line.quantity());
        }
        lines.sort(String::compareTo);
        raw.append("lifts=").append(String.join(",", lines));
        if (!equipments.isEmpty()) {
            raw.append("|equipment-v1|equipments=");
            lines.clear();
            for (EquipmentLine line : equipments) {
                lines.add(line.equipmentModelId() + ":" + line.startAt() + ":" + line.endAt()
                        + ":" + line.quantity());
            }
            lines.sort(String::compareTo);
            raw.append(String.join(",", lines));
        }
        return sha256Hex(raw.toString());
    }

    private static String sha256Hex(String value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException ex) {
            // SHA-256 是 JLS 要求每个 JVM 必须提供的算法，此处不可达。
            throw new IllegalStateException("JVM 缺少 SHA-256", ex);
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 按营地业务时区展开服务日。
     * OVERNIGHT 使用半开住宿夜区间；DAY_PASS 在同一业务日内计一个服务日。
     */
    public static List<LocalDate> serviceDates(String stayMode,
                                               OffsetDateTime startAt,
                                               OffsetDateTime endAt,
                                               ZoneId businessZone) {
        LocalDate from = startAt.atZoneSameInstant(businessZone).toLocalDate();
        LocalDate to = endAt.atZoneSameInstant(businessZone).toLocalDate();
        if ("DAY_PASS".equals(stayMode)) {
            return from.equals(to) ? List.of(from) : List.of();
        }
        if (!"OVERNIGHT".equals(stayMode)) {
            return List.of();
        }
        Map<LocalDate, Boolean> dates = new LinkedHashMap<>();
        for (LocalDate d = from; d.isBefore(to); d = d.plusDays(1)) {
            dates.put(d, Boolean.TRUE);
        }
        return List.copyOf(dates.keySet());
    }

    /** 空值安全的可选访问，避免编排层散落 null 判断。 */
    public static <T> Optional<T> opt(T value) {
        return Optional.ofNullable(value);
    }

    /** 便利：把可空金额转成非空。 */
    public static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
