package edu.sysu.snowfield.pricing.application;

import java.time.LocalDate;
import java.util.List;

public interface PriceAdminPort {
    record RuleRow(String id, String campgroundId, String resourceTypeId, String stayMode, String ruleType,
                   String operation, String value, int priority, LocalDate validFrom, LocalDate validTo,
                   boolean enabled, String description, String weekdays, String dates) {}

    long count(long camp);
    List<RuleRow> list(long camp, int size, long offset);
    Long lockCamp(long camp);
    boolean supports(long camp, Long type, String mode);
    long insert(PriceRuleInput rule);
    int replace(long id, PriceRuleInput rule);
    void clearWeekdays(long id);
    void clearDates(long id);
    void addWeekday(long id, int day);
    void addDate(long id, LocalDate date);
    boolean conflict(long camp);
}
