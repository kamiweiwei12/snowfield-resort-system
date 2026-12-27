package edu.sysu.snowfield.pricing.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public interface PackageAdminPort {
    record Row(String id, String campgroundId, String code, String name, int stayNights,
               String pricingValue, LocalDate validFrom, LocalDate validTo, boolean enabled, OffsetDateTime updatedAt) {}

    long count(long camp);
    List<Row> list(long camp, int size, long offset);
    Integer nights(long camp, long id);
    int update(long id, PackageUpdate input);
}
