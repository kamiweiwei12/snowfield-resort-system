package edu.sysu.snowfield.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import edu.sysu.snowfield.pricing.domain.MultiDayDiscount;
import edu.sysu.snowfield.pricing.domain.TicketDiscount;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.catalog.application.CatalogQueryPort;
import edu.sysu.snowfield.catalog.application.ResourceSnapshot;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.lodging.application.LodgingConflictException;
import edu.sysu.snowfield.lodging.application.LodgingReservationPort;
import edu.sysu.snowfield.order.application.OrderWritePort;
import edu.sysu.snowfield.pricing.application.PricingQueryPort;
import edu.sysu.snowfield.pricing.application.OfferPort;
import edu.sysu.snowfield.pricing.domain.PriceCalculator;
import edu.sysu.snowfield.rental.application.RentalReservationPort;
import edu.sysu.snowfield.winter.application.WinterReservationPort;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 预订编排中心（ADR-009）：唯一开启跨模块事务的地方。
 *
 * <p>一次创建订单在**单个事务**内完成：幂等检查 → 重算价格 → 建订单主体 → 逐行建明细 →
 * 写价格快照 → 建住宿占用。任一住宿占用冲突或校验失败都会使整单回滚，不产生孤儿数据
 * （契约 §2：混合购物车在单个事务内原子创建）。</p>
 *
 * <p>并发正确性不依赖「先查后写」：住宿重叠由数据库排斥约束裁决，
 * 本服务只负责把冲突翻译为 {@code BOOKING_CONFLICT}。</p>
 */
@Service
public class BookingApplicationService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int HOLD_MINUTES = 15;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final OfferPort offers;
    private final CatalogQueryPort catalogQuery;
    private final PricingQueryPort pricingQuery;
    private final OrderWritePort orderWrite;
    private final LodgingReservationPort lodgingReservation;
    private final WinterReservationPort winterReservation;
    private final RentalReservationPort rentalReservation;
    private final OrderNumberGenerator orderNumberGenerator;

    public BookingApplicationService(OfferPort offers, CatalogQueryPort catalogQuery,
                                     PricingQueryPort pricingQuery,
                                     OrderWritePort orderWrite,
                                     LodgingReservationPort lodgingReservation,
                                     WinterReservationPort winterReservation,
                                     RentalReservationPort rentalReservation,
                                     OrderNumberGenerator orderNumberGenerator) {
        this.offers = offers;
        this.catalogQuery = catalogQuery;
        this.pricingQuery = pricingQuery;
        this.orderWrite = orderWrite;
        this.lodgingReservation = lodgingReservation;
        this.winterReservation = winterReservation;
        this.rentalReservation = rentalReservation;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    /**
     * 创建住宿订单。
     *
     * @throws BusinessException {@code IDEMPOTENCY_CONFLICT} 同键不同请求；
     *                           {@code RESOURCE_NOT_FOUND} 资源不可售；
     *                           {@code INVALID_TIME_RANGE} 起止非法；
     *                           {@code PRICE_CHANGED} 用户看到的报价已过期；
     *                           {@code PRICE_RULE_CONFLICT} 价格规则冲突；
     *                           {@code BOOKING_CONFLICT} 时段已被占用
     */
    @Transactional
    public CreatedLodgingOrder createLodgingOrder(CreateLodgingOrderCommand command) {
        if (command.lodgings().isEmpty() && command.skis().isEmpty() && command.lifts().isEmpty()
                && command.equipments().isEmpty() && command.packages().isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "至少需要一个可预订项目");
        }
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "Idempotency-Key 不能为空");
        }
        if (command.idempotencyKey().codePointCount(0, command.idempotencyKey().length()) > 128) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "Idempotency-Key 最多128个字符");
        }
        validateContact(command);
        if (command.lodgings().stream().anyMatch(java.util.Objects::isNull)
                || command.skis().stream().anyMatch(java.util.Objects::isNull)
                || command.lifts().stream().anyMatch(java.util.Objects::isNull)
                || command.equipments().stream().anyMatch(java.util.Objects::isNull)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "订单项目不能为空");
        }

        String fingerprint = command.fingerprint();

        // 1. 幂等：先按 (userId,key) 取得事务级锁，消除并发“先查后插”竞态；
        // 同键同请求返回原结果，同键不同请求冲突。
        orderWrite.lockCreateIdempotencyKey(command.userId(), command.idempotencyKey());
        var existing = orderWrite.findByUserAndIdempotencyKey(command.userId(), command.idempotencyKey());
        if (existing.isPresent()) {
            var order = existing.get();
            if (!order.requestFingerprint().equals(fingerprint)) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT,
                        "相同幂等键对应了不同的请求内容");
            }
            return new CreatedLodgingOrder(order.orderId(), order.orderNo(), order.status(),
                    currentTotal(order.orderId()), order.expiresAt(), true);
        }

        // 2. 校验并重算价格（服务端权威，客户端 expectedTotal 只用于发现价格变化）
        var pricedOrder = price(command.expanded(), true);
        var total = pricedOrder.total();
        var campgroundId = pricedOrder.campgroundId();
        if (command.expectedTotal() != null && !command.expectedTotal().isBlank()) {
            BigDecimal expected;
            try {
                expected = new BigDecimal(command.expectedTotal()).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException exception) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "expectedTotal 必须是十进制金额");
            }
            if (expected.compareTo(total) != 0) {
                throw new BusinessException(ErrorCode.PRICE_CHANGED,
                        "价格已变化，请确认最新报价",
                        java.util.Map.of("newTotal", total.toPlainString(), "quote", pricedOrder.quote()));
            }
        }

        // 3. 建订单主体
        OffsetDateTime expiresAt = OffsetDateTime.now(BUSINESS_ZONE).plusMinutes(HOLD_MINUTES);
        String orderNo = orderNumberGenerator.next();
        long orderId = orderWrite.createOrder(new OrderWritePort.NewOrder(
                orderNo, command.userId(), campgroundId, "PENDING_PAYMENT", total,
                command.contact().name(), command.contact().phone(), command.remark(),
                command.idempotencyKey(), fingerprint, expiresAt));

        // 4. 逐行建明细、快照与占用（任一冲突整单回滚）
        List<Long> ids = new ArrayList<>();
        for (var summary : pricedOrder.summaries()) {
            var offer = summary.offer();
            ids.add(orderWrite.createPackage(new OrderWritePort.NewPackage(orderId, offer.id(), offer.code(),
                    offer.name(), offer.pricingMode(), offer.pricingValue(), summary.discount().amount(), summary.subtotal())));
        }
        for (PricedLine priced : pricedOrder.rooms()) {
            long itemId = orderWrite.createItem(pricedOrder.item(ids, priced.line().resourceUnitId(),
                    orderId, "LODGING", priced.itemName(), "HELD", 1,
                    priced.unitPrice(), priced.subtotal(), priced.explanationJson()));

            orderWrite.createSnapshotLines(priced.snapshotLines(itemId));

            try {
                lodgingReservation.hold(itemId, priced.line().resourceUnitId(), priced.line().stayMode(),
                        priced.line().startAt(), priced.line().endAt(), priced.line().guestCount());
            } catch (LodgingConflictException conflict) {
                throw new BusinessException(ErrorCode.BOOKING_CONFLICT, conflict.getMessage());
            }
        }

        for (WinterPricedLine priced : pricedOrder.winter()) {
            long itemId = orderWrite.createItem(pricedOrder.item(ids, priced.resourceId(),
                    orderId, priced.itemType(), priced.itemName(), "HELD", priced.quantity(),
                    priced.unitPrice(), priced.subtotal(), priced.explanationJson()));
            if (priced.ski()) {
                winterReservation.reserveSki(itemId, priced.resourceId(), priced.quantity());
            } else {
                winterReservation.reserveLift(itemId, priced.resourceId(), priced.quantity());
            }
        }

        for (EquipmentPricedLine priced : pricedOrder.gear()) {
            long itemId = orderWrite.createItem(pricedOrder.item(ids, priced.line().equipmentModelId(),
                    orderId, "EQUIPMENT_RENTAL", priced.itemName(), "HELD", priced.line().quantity(),
                    priced.unitPrice(), priced.subtotal(), priced.explanationJson()));
            var line = priced.line();
            long rentalId = rentalReservation.createRental(new RentalReservationPort.NewRental(
                    itemId, line.equipmentModelId(), line.startAt(), line.endAt(),
                    line.quantity(), "RESERVED"));
            if ("ASSET".equals(priced.trackingMode())) {
                for (int i = 0; i < line.quantity(); i++) {
                    long assetId = rentalReservation.findAvailableAsset(line.equipmentModelId(),
                            line.startAt(), line.endAt())
                            .orElseThrow(() -> new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                                    "可用资产不足：" + line.equipmentModelId()));
                    rentalReservation.bindAsset(rentalId, assetId, line.startAt(), line.endAt(), "RESERVED");
                    rentalReservation.recordMovement(new RentalReservationPort.NewMovement(
                            line.equipmentModelId(), assetId, itemId, "RESERVE", 1, null,
                            "EQUIPMENT_RESERVED"));
                }
            } else {
                rentalReservation.recordMovement(new RentalReservationPort.NewMovement(
                        line.equipmentModelId(), null, itemId, "RESERVE", line.quantity(), null,
                        "EQUIPMENT_RESERVED"));
            }
        }

        return new CreatedLodgingOrder(
                orderId, orderNo, "PENDING_PAYMENT", total.toPlainString(), expiresAt, false);
    }


    public record CatalogPart(String id, String itemType, int quantity, String resourceTypeId,
                              String skiProductId, String equipmentModelId) {}
    public record CatalogOffer(String id, String campgroundId, String code, String name, String description,
                               int stayNights, String pricingMode, String pricingValue, LocalDate validFrom,
                               LocalDate validTo, List<CatalogPart> components) {}

    @Transactional(readOnly = true)
    public List<CatalogOffer> catalog(long camp, LocalDate arrival) {
        return offers.available(camp, arrival).stream()
                .map(o -> new PackagePlan.Entry(o, offers.components(o.id(), false)))
                .filter(PackagePlan.Entry::supported).map(entry -> {
                    var o = entry.offer();
                    return new CatalogOffer(Long.toString(o.id()), Long.toString(camp), o.code(), o.name(),
                            o.description(), o.stayNights(), o.pricingMode(), o.pricingValue().toPlainString(),
                            o.validFrom(), o.validTo(), entry.components().stream().map(c -> new CatalogPart(
                                    Long.toString(c.id()), c.itemType(), c.quantity(),
                                    java.util.Objects.toString(c.resourceTypeId(), null),
                                    java.util.Objects.toString(c.skiProductId(), null),
                                    java.util.Objects.toString(c.equipmentModelId(), null))).toList());
                }).toList();
    }

    @Transactional(readOnly = true)
    public MixedQuote quote(CreateLodgingOrderCommand request) {
        if (request.lodgings().isEmpty() && request.packages().isEmpty() && request.skis().isEmpty()
                && request.lifts().isEmpty() && request.equipments().isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "请至少选择一个项目");
        }
        return price(request.expanded(), false).quote();
    }

    private PricedOrder price(CreateLodgingOrderCommand command, boolean locking) {
        PackagePlan plan = new PackagePlan();
        plan.load(offers, command.packages(), locking);
        List<PricedLine> pricedLines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        Long campgroundId = null;
        Set<Long> selectedResourceIds = new HashSet<>();
        // 多房订单按单元 ID 升序加锁。同一单元的预订依次写入，避免并发检查排斥约束时互相等待。
        if (locking) command.lodgings().stream().map(line -> line.resourceUnitId()).distinct().sorted()
                .forEach(catalogQuery::lockForBooking);

        for (var line : command.lodgings()) {
            if (!selectedResourceIds.add(line.resourceUnitId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                        "同一创建请求不能重复选择资源：" + line.resourceUnitId());
            }
            ResourceSnapshot resource = catalogQuery.findResourceUnit(line.resourceUnitId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                            "资源不存在或不可售：" + line.resourceUnitId()));

            if (campgroundId == null) {
                campgroundId = resource.campgroundId();
            } else if (!campgroundId.equals(resource.campgroundId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                        "一个订单内的全部项目必须属于同一营地");
            }

            requireActivePeriod(line.startAt(), line.endAt());
            if (!catalogQuery.supportsStayMode(resource.resourceTypeId(), line.stayMode())) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN,
                        "该资源类型不支持住宿模式：" + line.stayMode());
            }
            if (CreateLodgingOrderCommand.serviceDates(
                    line.stayMode(), line.startAt(), line.endAt(), BUSINESS_ZONE).isEmpty()) {
                throw new BusinessException(ErrorCode.INVALID_TIME_RANGE,
                        "住宿区间必须至少覆盖一个服务日");
            }
            if (!catalogQuery.isOpenForStay(
                    line.resourceUnitId(), line.stayMode(), line.startAt(), line.endAt())) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN,
                        "所选资源不在可预订开放窗口内：" + line.resourceUnitId());
            }
            if (catalogQuery.hasActiveMaintenanceOverlap(
                    line.resourceUnitId(), line.startAt(), line.endAt())) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN,
                        "所选资源在请求时段内处于维修状态：" + line.resourceUnitId());
            }
            if (line.guestCount() <= 0) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "入住人数必须大于 0");
            }
            if (line.guestCount() > resource.capacity()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                        "入住人数超过该资源容量：" + resource.capacity());
            }

            PricedLine priced = priceLine(line, resource);
            if (!locking && lodgingReservation.hasActiveOverlap(line.resourceUnitId(), line.startAt(), line.endAt())) {
                throw new BusinessException(ErrorCode.BOOKING_CONFLICT);
            }
            var stay = MultiDayDiscount.calculate(priced.pendingSnapshots().stream()
                    .map(day -> new MultiDayDiscount.Charge(day.serviceDate(), day.amount())).toList());
            plan.room(line.resourceUnitId(), resource.campgroundId(), resource.resourceTypeId(), priced.subtotal(), stay);
            if (plan.index("LODGING", line.resourceUnitId()) == null && stay.amount().signum() > 0) {
                priced = priced.discounted(stay);
            }
            pricedLines.add(priced);
            total = total.add(priced.subtotal());
        }

        // 固定锁顺序：住宿校验完成后，滑雪场次 ID 升序，再按缆车时段 ID 升序。
        List<TicketDiscount.Session> tickets = new ArrayList<>();
        List<WinterPricedLine> winterLines = new ArrayList<>();
        Set<Long> skiIds = new HashSet<>();
        for (var line : command.skis().stream()
                .sorted(java.util.Comparator.comparingLong(CreateLodgingOrderCommand.SkiLine::skiSessionId))
                .toList()) {
            if (line.skiSessionId() <= 0 || line.quantity() <= 0 || !skiIds.add(line.skiSessionId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "滑雪场次ID和数量必须为正且不得重复");
            }
            var session = winterReservation.findSkiSession(line.skiSessionId(), locking)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                            "滑雪场次不存在或产品不可售：" + line.skiSessionId()));
            campgroundId = sameCampground(campgroundId, session.campgroundId());
            ensureNotStarted("滑雪场次", session.id(), session.startAt());
            ensureCapacity("滑雪场次", session.id(), session.status(), session.capacity(),
                    session.reservedQuantity(), line.quantity());
            BigDecimal subtotal = session.basePrice().multiply(BigDecimal.valueOf(line.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            plan.ski(session, subtotal);
            if ("SKI_TICKET".equals(session.productKind()) && plan.index("SKI_TICKET", session.id()) == null) {
                tickets.add(new TicketDiscount.Session(session.id(), session.productId(), session.startAt(),
                        line.quantity(), session.basePrice()));
            }
            winterLines.add(new WinterPricedLine(session.productKind(), session.productName(), line.quantity(),
                    session.basePrice(), subtotal, toJson(List.of("ski_product.base_price")),
                    session.id(), true));
            total = total.add(subtotal);
        }

        var shares = TicketDiscount.calculate(tickets);
        for (int i = 0; i < winterLines.size(); i++) {
            var ticket = winterLines.get(i);
            var parts = shares.get(ticket.resourceId());
            if (parts == null) continue;
            BigDecimal saving = parts.stream().map(TicketDiscount.Share::saving).reduce(BigDecimal.ZERO, BigDecimal::add);
            total = total.subtract(saving);
            var notes = parts.stream().map(p -> p.date() + " · " + p.quantity() + " 张连续 " + p.days()
                    + " 天，优惠 ¥" + p.saving().toPlainString()).toList();
            winterLines.set(i, new WinterPricedLine(ticket.itemType(), ticket.itemName(), ticket.quantity(),
                    ticket.unitPrice(), ticket.subtotal().subtract(saving),
                    discountedJson(ticket.explanationJson(), saving, notes), ticket.resourceId(), true));
        }
        Set<Long> liftIds = new HashSet<>();
        for (var line : command.lifts().stream()
                .sorted(java.util.Comparator.comparingLong(CreateLodgingOrderCommand.LiftLine::liftSlotId))
                .toList()) {
            if (line.liftSlotId() <= 0 || line.quantity() <= 0 || !liftIds.add(line.liftSlotId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "缆车时段ID和数量必须为正且不得重复");
            }
            var slot = winterReservation.findLiftSlot(line.liftSlotId(), locking)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                            "缆车时段不存在或缆车不可售：" + line.liftSlotId()));
            campgroundId = sameCampground(campgroundId, slot.campgroundId());
            ensureNotStarted("缆车时段", slot.id(), slot.startAt());
            ensureCapacity("缆车时段", slot.id(), slot.status(), slot.capacity(),
                    slot.reservedQuantity(), line.quantity());
            BigDecimal subtotal = slot.basePrice().multiply(BigDecimal.valueOf(line.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            winterLines.add(new WinterPricedLine("LIFT_SLOT", slot.liftName(), line.quantity(),
                    slot.basePrice(), subtotal, toJson(List.of("lift_slot.base_price")), slot.id(), false));
            total = total.add(subtotal);
        }

        // 装备：固定锁顺序按 model_id 升序；锁定型号行、重算含押金的按次价、校验可用量。
        List<EquipmentPricedLine> equipmentLines = new ArrayList<>();
        Set<Long> equipmentIds = new HashSet<>();
        for (var line : command.equipments().stream()
                .sorted(java.util.Comparator.comparingLong(CreateLodgingOrderCommand.EquipmentLine::equipmentModelId))
                .toList()) {
            if (line.equipmentModelId() <= 0 || line.quantity() <= 0
                    || !equipmentIds.add(line.equipmentModelId())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "装备型号ID和数量必须为正且不得重复");
            }
            if (line.startAt() == null || line.endAt() == null || !line.endAt().isAfter(line.startAt())) {
                throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "装备租期区间无效");
            }
            if (!line.startAt().isAfter(OffsetDateTime.now())) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN,
                        "装备租期已开始或已结束：" + line.equipmentModelId());
            }
            var model = (locking ? rentalReservation.lockModel(line.equipmentModelId())
                    : rentalReservation.findModel(line.equipmentModelId()))
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                            "装备型号不存在或不可售：" + line.equipmentModelId()));
            campgroundId = sameCampground(campgroundId, model.campgroundId());
            if (!"ACTIVE".equals(model.status())) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN, "装备型号未启用：" + line.equipmentModelId());
            }
            int available;
            if ("BULK".equals(model.trackingMode())) {
                if (locking) rentalReservation.lockStock(line.equipmentModelId());
                available = rentalReservation.bulkTotalMinusMaintenance(line.equipmentModelId())
                        - rentalReservation.overlappingReserved(line.equipmentModelId(),
                                line.startAt(), line.endAt());
            } else {
                available = rentalReservation.countAvailableAssets(line.equipmentModelId(),
                        line.startAt(), line.endAt());
            }
            if (available < line.quantity()) {
                throw new BusinessException(ErrorCode.INVENTORY_INSUFFICIENT,
                        "装备可用量不足：" + line.equipmentModelId() + "，可用 " + available);
            }
            BigDecimal unitPrice = model.rentalPrice().add(model.depositAmount())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(line.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            plan.equipment(model.modelId(), subtotal, model.depositAmount().multiply(BigDecimal.valueOf(line.quantity())));
            equipmentLines.add(new EquipmentPricedLine(line, model.name(), model.trackingMode(),
                    model.rentalPrice(), model.depositAmount(), unitPrice, subtotal,
                    toJson(List.of("equipment_model.rental_price=" + model.rentalPrice().toPlainString(),
                            "deposit_amount=" + model.depositAmount().toPlainString()))));
            total = total.add(subtotal);
        }

        total = total.setScale(2, RoundingMode.HALF_UP);

        var summaries = plan.settle();
        for (var summary : summaries) total = total.subtract(summary.discount().amount());
        return new PricedOrder(campgroundId, total, pricedLines, winterLines, equipmentLines, plan, summaries);
    }

    public record PackageQuote(String packageOfferId, String name, String subtotalBeforeDiscount,
                               String depositAmount, String discountAmount, String payableAmount, String discountSource) {}
    public record WinterQuote(String itemType, String targetId, String name, int quantity,
                              String subtotal, Integer packageIndex, String multiDayDiscount) {}
    public record RoomQuote(CreateLodgingOrderCommand.LodgingLine selection, String name, String subtotal,
                            List<OrderWritePort.SnapshotLine> days, Integer packageIndex, String multiDayDiscount) {}
    public record MixedQuote(String totalAmount, List<RoomQuote> items, List<WinterQuote> winterItems,
                             List<PackageQuote> packages) {}

    private record PricedOrder(long campgroundId, BigDecimal total, List<PricedLine> rooms,
                               List<WinterPricedLine> winter, List<EquipmentPricedLine> gear,
                               PackagePlan plan, List<PackagePlan.Summary> summaries) {
        OrderWritePort.NewItem item(List<Long> ids, long key, long orderId, String type, String name,
                                    String status, int quantity, BigDecimal unit, BigDecimal subtotal, String explanation) {
            Integer index = plan.index(type, key);
            if (index != null) {
                var json = (tools.jackson.databind.node.ObjectNode) JSON.readTree(explanation);
                json.put("discountSource", summaries.get(index).source());
                json.put("packageDiscount", plan.allocation(type, key).toPlainString());
                explanation = json.toString();
            }
            return new OrderWritePort.NewItem(index == null ? null : ids.get(index), orderId, type, name,
                    status, quantity, unit, subtotal, explanation);
        }

        MixedQuote quote() {
            List<WinterQuote> items = new ArrayList<>();
            for (var w : winter) items.add(new WinterQuote(w.itemType(), Long.toString(w.resourceId()), w.itemName(),
                    w.quantity(), w.subtotal().toPlainString(), plan.index(w.itemType(), w.resourceId()),
                    w.unitPrice().multiply(BigDecimal.valueOf(w.quantity())).subtract(w.subtotal()).toPlainString()));
            for (var g : gear) {
                long id = g.line().equipmentModelId();
                items.add(new WinterQuote("EQUIPMENT_RENTAL", Long.toString(id), g.itemName(), g.line().quantity(),
                        g.subtotal().toPlainString(), plan.index("EQUIPMENT_RENTAL", id), "0.00"));
            }
            return new MixedQuote(total.toPlainString(), rooms.stream().map(r -> new RoomQuote(r.line(), r.itemName(),
                    r.subtotal().toPlainString(), r.pendingSnapshots(), plan.index("LODGING", r.line().resourceUnitId()), r.saving().toPlainString()))
                    .toList(), items, summaries.stream().map(s -> new PackageQuote(Long.toString(s.offer().id()),
                    s.offer().name(), s.subtotal().toPlainString(), s.deposit().toPlainString(),
                    s.discount().amount().toPlainString(), s.subtotal().subtract(s.discount().amount()).toPlainString(), s.source()))
                    .toList());
        }
    }

    private static Long sameCampground(Long current, long candidate) {
        if (current != null && current.longValue() != candidate) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "一个订单内的全部项目必须属于同一营地");
        }
        return candidate;
    }

    private static void ensureCapacity(String label, long id, String status,
                                       int capacity, int reserved, int requested) {
        if (!"OPEN".equals(status)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN, label + "未开放：" + id);
        }
        if (capacity - reserved < requested) {
            throw new BusinessException(ErrorCode.CAPACITY_EXCEEDED, label + "剩余容量不足：" + id);
        }
    }

    private static void ensureNotStarted(String label, long id, OffsetDateTime startAt) {
        if (startAt == null || !startAt.isAfter(OffsetDateTime.now())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_OPEN, label + "已开始或已结束：" + id);
        }
    }

    private static void validateContact(CreateLodgingOrderCommand command) {
        if (command.contact() == null
                || command.contact().name() == null || command.contact().name().isBlank()
                || command.contact().phone() == null || command.contact().phone().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "联系人姓名和电话不能为空");
        }
        if (command.contact().name().codePointCount(0, command.contact().name().length()) > 64
                || command.contact().phone().codePointCount(0, command.contact().phone().length()) > 32
                || command.remark() != null
                && command.remark().codePointCount(0, command.remark().length()) > 500) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "联系人或备注长度超限");
        }
    }

    static void requireActivePeriod(OffsetDateTime startAt, OffsetDateTime endAt) {
        if (startAt == null || endAt == null) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "起止时间不能为空");
        }
        // 半开区间 [start, end)：end 必须严格晚于 start
        if (!endAt.isAfter(startAt)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "结束时间必须晚于开始时间");
        }
        // 允许当日仍可履约的住宿，半开区间到达结束时刻即失效。
        if (!endAt.isAfter(OffsetDateTime.now())) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "所选住宿时段已结束，请重新选择日期");
        }
    }

    private PricedLine priceLine(CreateLodgingOrderCommand.LodgingLine line, ResourceSnapshot resource) {
        List<LocalDate> dates = CreateLodgingOrderCommand.serviceDates(
                line.stayMode(), line.startAt(), line.endAt(), BUSINESS_ZONE);
        if (dates.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "住宿区间必须至少覆盖一个服务日");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderWritePort.SnapshotLine> snapshots = new ArrayList<>();
        List<String> explanations = new ArrayList<>();

        for (LocalDate date : dates) {
            List<PriceCalculator.Rule> rules = pricingQuery.findRulesFor(
                    resource.campgroundId(), resource.resourceTypeId(), line.stayMode(), date);

            PriceCalculator.Result result = PriceCalculator.priceFor(resource.basePrice(), rules);
            if (result.hasConflict()) {
                throw new BusinessException(ErrorCode.PRICE_RULE_CONFLICT,
                        "价格规则冲突：日期 " + date + " 在优先级 " + result.conflict().priority()
                                + " 上存在多条规则 " + result.conflict().ruleNames(),
                        java.util.Map.of("serviceDate", date.toString()));
            }

            subtotal = subtotal.add(result.unitPrice());
            explanations.add(date + "：" + result.explanation(date));

            Long ruleId = result.winner() == null ? null : result.winner().ruleId();
            snapshots.add(new OrderWritePort.SnapshotLine(
                    -1, // 占位，建明细后回填
                    date,
                    ruleId,
                    result.winner() == null ? null : result.winner().name(),
                    result.winner() == null ? null : result.winner().operation(),
                    result.winner() == null ? null : result.winner().value(),
                    result.unitPrice()));
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        String explanationJson = toJson(explanations);

        return new PricedLine(line, resource, resource.name(),
                subtotal, subtotal, explanationJson, snapshots, BigDecimal.ZERO.setScale(2));
    }

    private String currentTotal(long orderId) {
        // 幂等重放时直接返回既有订单记录中的总额（不再重算，避免规则变更影响历史单）
        return orderWrite.findTotalByOrderId(orderId).map(BigDecimal::toPlainString).orElse("0.00");
    }

    private static String toJson(List<String> parts) {
        try {
            return JSON.writeValueAsString(java.util.Map.of("explanation", parts));
        } catch (JacksonException exception) {
            throw new IllegalStateException("价格说明 JSON 序列化失败", exception);
        }
    }

    /** 计价中间结果。 */
    private static String discountedJson(String original, BigDecimal saving, List<String> notes) {
        var json = (tools.jackson.databind.node.ObjectNode) JSON.readTree(original);
        json.put("discountSource", "MULTI_DAY");
        json.put("multiDayDiscount", saving.toPlainString());
        var explanation = (tools.jackson.databind.node.ArrayNode) json.get("explanation");
        notes.forEach(explanation::add);
        return json.toString();
    }

    private record PricedLine(
            CreateLodgingOrderCommand.LodgingLine line,
            ResourceSnapshot resource,
            String itemName,
            BigDecimal unitPrice,
            BigDecimal subtotal,
            String explanationJson,
            List<OrderWritePort.SnapshotLine> pendingSnapshots, BigDecimal saving) {
        PricedLine discounted(MultiDayDiscount stay) {
            var net = subtotal.subtract(stay.amount());
            List<OrderWritePort.SnapshotLine> days = new ArrayList<>();
            List<String> notes = new ArrayList<>();
            for (int i = 0; i < pendingSnapshots.size(); i++) {
                var s = pendingSnapshots.get(i);
                var day = stay.days().get(i);
                days.add(new OrderWritePort.SnapshotLine(-1, s.serviceDate(), s.ruleId(), s.ruleNameSnapshot(),
                        s.operationSnapshot(), s.ruleValueSnapshot(), day.payable()));
                notes.add(day.charge().date() + " · 连住 " + day.consecutiveDays() + " 晚，原价 ¥"
                        + day.charge().base().toPlainString() + "，优惠 ¥" + day.saving().toPlainString());
            }
            return new PricedLine(line, resource, itemName, net, net,
                    discountedJson(explanationJson, stay.amount(), notes), days, stay.amount());
        }


        List<OrderWritePort.SnapshotLine> snapshotLines(long orderItemId) {
            return pendingSnapshots.stream()
                    .map(s -> new OrderWritePort.SnapshotLine(
                            orderItemId, s.serviceDate(), s.ruleId(), s.ruleNameSnapshot(),
                            s.operationSnapshot(), s.ruleValueSnapshot(), s.amount()))
                    .toList();
        }
    }

    private record WinterPricedLine(String itemType, String itemName, int quantity,
                                    BigDecimal unitPrice, BigDecimal subtotal,
                                    String explanationJson, long resourceId, boolean ski) {
    }

    /** 装备计价中间结果：unit_price = rental_price + deposit_amount（D-024）。 */
    private record EquipmentPricedLine(CreateLodgingOrderCommand.EquipmentLine line,
                                       String itemName, String trackingMode,
                                       BigDecimal rentalPrice, BigDecimal depositAmount,
                                       BigDecimal unitPrice, BigDecimal subtotal,
                                       String explanationJson) {
    }
}
