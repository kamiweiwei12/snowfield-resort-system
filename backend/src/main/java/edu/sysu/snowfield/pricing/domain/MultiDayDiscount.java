package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** One eligible unit per date. The caller separates unrelated products and excludes deposits. */
public record MultiDayDiscount(BigDecimal amount, List<Day> days) {
    public record Charge(LocalDate date, BigDecimal base) {
        public Charge {
            Objects.requireNonNull(date);
            if (base.signum() < 0) throw new IllegalArgumentException("计价金额不能为负");
            base = base.setScale(2, RoundingMode.UNNECESSARY);
        }
    }

    public record Day(Charge charge, int consecutiveDays, BigDecimal rate, BigDecimal saving) {
        public BigDecimal payable() {
            return charge.base().subtract(saving);
        }
    }

    public MultiDayDiscount {
        days = List.copyOf(days);
    }

    public static BigDecimal rateFor(int days) {
        if (days < 1) throw new IllegalArgumentException("连续天数必须为正");
        int percent = days >= 7 ? 20 : days >= 5 ? 15 : days >= 3 ? 10 : days == 2 ? 5 : 0;
        return BigDecimal.valueOf(percent, 2);
    }

    /** Round once per uninterrupted span. Equal remainders go to earlier service dates. */
    public static MultiDayDiscount calculate(List<Charge> charges) {
        var sorted = charges.stream().sorted(Comparator.comparing(Charge::date)).toList();
        var days = new ArrayList<Day>(sorted.size());
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        int start = 0;
        while (start < sorted.size()) {
            int end = start + 1;
            while (end < sorted.size()) {
                long gap = ChronoUnit.DAYS.between(sorted.get(end - 1).date(), sorted.get(end).date());
                if (gap == 0) throw new IllegalArgumentException("同一份服务不能重复计入同一天");
                if (gap > 1) break;
                end++;
            }
            var span = sorted.subList(start, end);
            var rate = rateFor(span.size());
            var discount = PackageDiscount.calculate(span.stream().map(Charge::base).toList(), rate);
            total = total.add(discount.amount());
            for (int i = 0; i < span.size(); i++) {
                days.add(new Day(span.get(i), span.size(), rate, discount.shares().get(i)));
            }
            start = end;
        }
        return new MultiDayDiscount(total, days);
    }

    /** Compare money on the same basket. Never add competing discounts together. */
    public BigDecimal bestSaving(BigDecimal packageSaving) {
        if (packageSaving.signum() < 0) throw new IllegalArgumentException("套餐优惠不能为负");
        return packageSaving.setScale(2, RoundingMode.UNNECESSARY).max(amount);
    }
}
