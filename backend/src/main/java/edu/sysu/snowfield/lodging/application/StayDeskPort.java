package edu.sysu.snowfield.lodging.application;

public interface StayDeskPort {
    record Stay(long resourceUnitId, String occupancyStatus, String itemStatus) {}

    Long lockOrder(long itemId);
    Stay lockStay(long itemId);
    Long lockUnit(long unitId);
    boolean occupied(long unitId);
    boolean withinPeriod(long itemId);
    int transition(long itemId, String previous, String target, String reason);
}
