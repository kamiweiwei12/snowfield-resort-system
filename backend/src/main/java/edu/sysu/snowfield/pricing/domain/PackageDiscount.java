package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Inputs exclude deposits, in component ID order. Allocate whole cents by largest remainder. */
public record PackageDiscount(BigDecimal amount, List<BigDecimal> shares) {
    public static PackageDiscount calculate(List<BigDecimal> bases, BigDecimal rate) {
        BigDecimal sum = bases.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal amount = sum.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        List<BigDecimal> shares = new ArrayList<>();
        List<BigDecimal> remainders = new ArrayList<>();
        BigDecimal left = amount;
        for (BigDecimal base : bases) {
            BigDecimal numerator = base.multiply(amount);
            BigDecimal share = sum.signum() == 0 ? amount : numerator.divide(sum, 2, RoundingMode.DOWN);
            shares.add(share);
            remainders.add(numerator.subtract(share.multiply(sum)));
            left = left.subtract(share);
        }
        IntStream.range(0, bases.size()).boxed()
                .sorted(Comparator.comparing(remainders::get, Comparator.reverseOrder()))
                .limit(left.movePointRight(2).longValueExact())
                .forEach(i -> shares.set(i, shares.get(i).add(new BigDecimal("0.01"))));
        return new PackageDiscount(amount, List.copyOf(shares));
    }
}
