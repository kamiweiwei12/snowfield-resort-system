package edu.sysu.snowfield.catalog.application;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

import edu.sysu.snowfield.common.web.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ResourceAdminService {
    private final ResourceAdminPort resources;

    public ResourceAdminService(ResourceAdminPort resources) {
        this.resources = resources;
    }

    public PageResponse<ResourceAdminPort.UnitView> list(long campgroundId, int page, int size) {
        long count = resources.count(campgroundId);
        return new PageResponse<>(page, size, count, (int) Math.ceil((double) count / size),
                resources.units(campgroundId, size, (long) page * size));
    }

    public List<ResourceAdminPort.Interval> calendar(long id, OffsetDateTime start, OffsetDateTime end) {
        if (!end.isAfter(start) || Duration.between(start, end).compareTo(Duration.ofDays(31)) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "请选择不超过31天的有效区间");
        }
        if (resources.status(id) == null) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        return resources.calendar(id, start, end);
    }

    @Transactional
    public void update(long id, String status) {
        String current = resources.lock(id);
        if (current == null) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        if ("RETIRED".equals(current)) throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION);
        if (!"ACTIVE".equals(status) && resources.occupied(id)) {
            throw new BusinessException(ErrorCode.BOOKING_CONFLICT);
        }
        resources.updateStatus(id, status);
    }
}
