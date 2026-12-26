package edu.sysu.snowfield.booking.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import edu.sysu.snowfield.booking.application.CreateLodgingOrderCommand.*;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.pricing.application.OfferPort;
import edu.sysu.snowfield.pricing.application.OfferPort.Component;
import edu.sysu.snowfield.pricing.application.OfferPort.Offer;
import edu.sysu.snowfield.pricing.domain.PackageDiscount;
import edu.sysu.snowfield.pricing.domain.MultiDayDiscount;
import edu.sysu.snowfield.winter.application.WinterReservationPort.SkiSession;

/** Request-local association between a selected resource and its immutable catalogue requirements. */
final class PackagePlan {
    static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    record Entry(Offer offer, List<Component> components) {
        boolean supported() {
            return (components.size() == 2 || components.size() == 3)
                    && count("LODGING", 1) == 1
                    && count("SKI_TICKET", 2) + count("SKI_LESSON", 2) == 1
                    && count("EQUIPMENT_RENTAL", 2) == components.size() - 2;
        }
        private long count(String kind, int quantity) {
            return components.stream().filter(c -> kind.equals(c.itemType()) && c.quantity() == quantity).count();
        }
    }
    record Key(String type, long id) {}
    record Line(int index, Component component, Choice choice) {}
    record Summary(Offer offer, BigDecimal subtotal, BigDecimal deposit, PackageDiscount discount, String source) {}

    private final Map<Key, Line> lines = new HashMap<>();
    private final List<Entry> entries = new ArrayList<>();
    private final Map<Line, MultiDayDiscount> stays = new HashMap<>();
    private final Map<Line, BigDecimal> amounts = new HashMap<>();
    private final Map<Integer, BigDecimal> deposits = new HashMap<>();
    private final Map<Line, BigDecimal> allocations = new HashMap<>();
    private final List<List<Line>> groups = new ArrayList<>();

    static void require(boolean ok) {
        if (!ok) throw new BusinessException(ErrorCode.PACKAGE_NOT_AVAILABLE, "套餐已失效或所选项目与套餐不符");
    }

    void load(OfferPort port, List<Bundle> bundles, boolean locking) {
        Map<Long, Entry> catalog = new HashMap<>();
        bundles.stream().map(Bundle::offerId).distinct().sorted().forEach(id -> {
            Offer offer = port.findOffer(id, locking);
            require(offer != null);
            Entry entry = new Entry(offer, port.components(id, locking));
            require(entry.supported());
            catalog.put(id, entry);
        });
        for (Bundle bundle : bundles) {
            Entry entry = catalog.get(bundle.offerId());
            require(entry.components().size() == bundle.choices().size());
            List<Line> group = new ArrayList<>();
            for (Component c : entry.components()) {
                Choice choice = bundle.choices().stream().filter(x -> x.componentId() == c.id()).findFirst().orElse(null);
                require(choice != null && c.itemType().equals(choice.type()) && c.quantity() == choice.quantity());
                Line line = new Line(groups.size(), c, choice);
                require(lines.putIfAbsent(new Key(choice.type(), choice.targetId()), line) == null);
                group.add(line);
            }
            Choice room = choice(group, "LODGING");
            LocalDate from = room.start().atZoneSameInstant(ZONE).toLocalDate();
            LocalDate until = room.end().atZoneSameInstant(ZONE).toLocalDate();
            require(room.guests() == 2 && ChronoUnit.DAYS.between(from, until) == entry.offer().stayNights()
                    && !from.isBefore(entry.offer().validFrom()) && !until.minusDays(1).isAfter(entry.offer().validTo()));
            Choice gear = choice(group, "EQUIPMENT_RENTAL");
            if (gear != null) require(find(gear.type(), gear.targetId()).component().equipmentModelId() == gear.targetId());
            groups.add(group);
            entries.add(entry);
        }
    }

    private static Choice choice(List<Line> group, String type) {
        return group.stream().map(Line::choice).filter(c -> type.equals(c.type())).findFirst().orElse(null);
    }

    Line find(String type, long id) { return lines.get(new Key(type, id)); }
    Integer index(String type, long id) {
        Line line = find(type, id);
        return line == null ? null : line.index();
    }
    BigDecimal allocation(String type, long id) { return allocations.get(find(type, id)); }

    void room(long id, long camp, long resourceType, BigDecimal amount, MultiDayDiscount stay) {
        Line line = find("LODGING", id);
        if (line == null) return;
        require(entries.get(line.index()).offer().campgroundId() == camp
                && line.component().resourceTypeId() == resourceType);
        amounts.put(line, amount);
        stays.put(line, stay);
    }

    void ski(SkiSession session, BigDecimal amount) {
        Line line = find(session.productKind(), session.id());
        if (line == null) return;
        require(line.component().skiProductId() == session.productId());
        var group = groups.get(line.index());
        Choice room = choice(group, "LODGING");
        LocalDate day = session.startAt().atZoneSameInstant(ZONE).toLocalDate();
        require(!day.isBefore(room.start().atZoneSameInstant(ZONE).toLocalDate())
                && !day.isAfter(room.end().atZoneSameInstant(ZONE).toLocalDate())
                && !day.isAfter(entries.get(line.index()).offer().validTo()));
        Choice gear = choice(group, "EQUIPMENT_RENTAL");
        if (gear != null) require(gear.start().isEqual(session.startAt()) && gear.end().isEqual(session.endAt()));
        amounts.put(line, amount);
    }

    void equipment(long id, BigDecimal amount, BigDecimal deposit) {
        Line line = find("EQUIPMENT_RENTAL", id);
        if (line == null) return;
        amounts.put(line, amount.subtract(deposit));
        deposits.put(line.index(), deposit);
    }

    List<Summary> settle() {
        List<Summary> result = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            List<Line> group = groups.get(i);
            require(group.stream().allMatch(amounts::containsKey));
            var offer = entries.get(i).offer();
            var bases = group.stream().map(amounts::get).toList();
            var discount = PackageDiscount.calculate(bases, offer.pricingValue());
            // D-035 allows exactly one room and one activity session per package.
            Line room = group.stream().filter(stays::containsKey).findFirst().orElseThrow();
            var stay = stays.get(room);
            String source = "PACKAGE";
            if (stay.bestSaving(discount.amount()).compareTo(discount.amount()) > 0) {
                source = "MULTI_DAY";
                discount = new PackageDiscount(stay.amount(), group.stream()
                        .map(line -> line.equals(room) ? stay.amount() : BigDecimal.ZERO.setScale(2)).toList());
            }
            for (int j = 0; j < group.size(); j++) allocations.put(group.get(j), discount.shares().get(j));
            var deposit = deposits.getOrDefault(i, BigDecimal.ZERO.setScale(2));
            result.add(new Summary(offer, bases.stream().reduce(deposit, BigDecimal::add), deposit, discount, source));
        }
        return result;
    }
}
