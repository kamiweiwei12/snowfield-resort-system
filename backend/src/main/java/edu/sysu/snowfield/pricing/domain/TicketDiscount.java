package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;

/** Assign each day's units in session order. Equal rank ranges share one calculation. */
public final class TicketDiscount {
    private TicketDiscount() {}
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public record Session(long id, long productId, OffsetDateTime start, int quantity, BigDecimal price) {}
    public record Share(LocalDate date, int days, long quantity, BigDecimal saving) {}

    public static Map<Long, List<Share>> calculate(List<Session> tickets) {
        Map<Long, List<Session>> products = new HashMap<>();
        for (Session ticket : tickets) {
            products.computeIfAbsent(ticket.productId(), k -> new ArrayList<>()).add(ticket);
        }
        Map<Long, List<Share>> result = new HashMap<>();
        for (var product : products.values()) calculateProduct(product, result);
        return result;
    }

    private static void calculateProduct(List<Session> product, Map<Long, List<Share>> result) {
        product.sort(Comparator.comparing((Session s) -> s.start().toInstant()).thenComparingLong(Session::id));
        Map<LocalDate, NavigableMap<Long, Session>> byDate = new TreeMap<>();
        Set<Long> boundaries = new TreeSet<>();
        for (Session s : product) {
            var day = byDate.computeIfAbsent(s.start().atZoneSameInstant(ZONE).toLocalDate(), d -> new TreeMap<>());
            long end = Math.addExact(day.isEmpty() ? 0L : day.lastKey(), s.quantity());
            day.put(end, s);
            boundaries.add(end);
        }
        long previous = 0;
        for (long end : boundaries) {
            List<MultiDayDiscount.Charge> charges = new ArrayList<>();
            for (var day : byDate.entrySet()) {
                var session = day.getValue().ceilingEntry(end);
                if (session != null) charges.add(new MultiDayDiscount.Charge(day.getKey(), session.getValue().price()));
            }
            for (var d : MultiDayDiscount.calculate(charges).days()) {
                if (d.consecutiveDays() < 2) continue;
                var date = d.charge().date();
                var s = byDate.get(date).ceilingEntry(end).getValue();
                long count = end - previous;
                result.computeIfAbsent(s.id(), k -> new ArrayList<>()).add(new Share(date, d.consecutiveDays(),
                        count, d.saving().multiply(BigDecimal.valueOf(count))));
            }
            previous = end;
        }
    }
}
