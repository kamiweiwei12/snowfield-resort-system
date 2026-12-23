package edu.sysu.snowfield.pricing.application;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import edu.sysu.snowfield.common.web.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PriceAdminService {
    private final PriceAdminPort rules;

    public PriceAdminService(PriceAdminPort rules) {
        this.rules = rules;
    }

    public record RuleView(String id, String campgroundId, String resourceTypeId, String stayMode,
                           String ruleType, String operation, String value, int priority,
                           LocalDate validFrom, LocalDate validTo, boolean enabled, String description,
                           List<Integer> weekdays, List<LocalDate> dates) {
        static RuleView from(PriceAdminPort.RuleRow row) {
            return new RuleView(row.id(), row.campgroundId(), row.resourceTypeId(), row.stayMode(),
                    row.ruleType(), row.operation(), row.value(), row.priority(), row.validFrom(),
                    row.validTo(), row.enabled(), row.description(),
                    row.weekdays() == null ? List.of() : Arrays.stream(row.weekdays().split(",")).map(Integer::valueOf).toList(),
                    row.dates() == null ? List.of() : Arrays.stream(row.dates().split(",")).map(LocalDate::parse).toList());
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<RuleView> list(long camp, int page, int size) {
        long total = rules.count(camp);
        return new PageResponse<>(page, size, total, (int) Math.ceil((double) total / size),
                rules.list(camp, size, (long) page * size).stream().map(RuleView::from).toList());
    }

    @Transactional
    public String save(Long id, PriceRuleInput rule) {
        if (rule.validFrom().isAfter(rule.validTo()) || rule.validFrom().getYear() < 1
                || rule.validTo().getYear() > 9999 || rule.dates().stream()
                .anyMatch(date -> date.isBefore(rule.validFrom()) || date.isAfter(rule.validTo()))) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "规则日期超出有效范围");
        }
        long camp = rule.campgroundId();
        if (rules.lockCamp(camp) == null) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        if (!rules.supports(camp, rule.resourceTypeId(), rule.stayMode())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "营地、资源类型与住宿模式不匹配");
        }
        long saved;
        if (id == null) {
            saved = rules.insert(rule);
        } else {
            saved = id;
            if (rules.replace(id, rule) != 1) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
            rules.clearWeekdays(id);
            rules.clearDates(id);
        }
        for (int day : rule.weekdays()) rules.addWeekday(saved, day);
        for (LocalDate date : rule.dates()) rules.addDate(saved, date);
        if (rules.conflict(camp)) throw new BusinessException(ErrorCode.PRICE_RULE_CONFLICT);
        return Long.toString(saved);
    }
}
