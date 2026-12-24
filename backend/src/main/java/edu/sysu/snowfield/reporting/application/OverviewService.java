package edu.sysu.snowfield.reporting.application;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;

@Service
public class OverviewService {
    private final OverviewPort port;

    public OverviewService(OverviewPort port) {
        this.port = port;
    }

    @Transactional(readOnly = true)
    public List<OverviewPort.Day> overview(LocalDate start, LocalDate end) {
        if (end == null) end = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        if (start == null) start = end.minusDays(29);
        if (start.isAfter(end) || start.getYear() < 1 || end.getYear() > 9999
                || end.isAfter(start.plusDays(365))) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "请选择 1 至 366 个自然日");
        }
        return port.daily(start, end);
    }
}
