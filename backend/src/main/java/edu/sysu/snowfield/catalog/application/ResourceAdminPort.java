package edu.sysu.snowfield.catalog.application;

import java.time.OffsetDateTime;
import java.util.List;

public interface ResourceAdminPort {
    record UnitView(String id, String resourceTypeId, String typeName, String code,
                    String name, int capacity, String status) {}
    record Interval(String source, String status, OffsetDateTime startAt, OffsetDateTime endAt,
                    String orderId) {}

    long count(long campgroundId);
    List<UnitView> units(long campgroundId, int limit, long offset);
    String status(long id);
    String lock(long id);
    boolean occupied(long id);
    void updateStatus(long id, String status);
    List<Interval> calendar(long id, OffsetDateTime start, OffsetDateTime end);
}
