package edu.sysu.snowfield.pricing.application;

import edu.sysu.snowfield.common.web.*;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PackageAdminService {
    private final PackageAdminPort offers;

    public PackageAdminService(PackageAdminPort offers) {
        this.offers = offers;
    }

    @Transactional(readOnly = true)
    public PageResponse<PackageAdminPort.Row> list(long camp, int page, int size) {
        long total = offers.count(camp);
        return new PageResponse<>(page, size, total, (int) Math.ceil((double) total / size),
                offers.list(camp, size, (long) page * size));
    }

    @Transactional
    public void update(long id, PackageUpdate input) {
        Integer nights = offers.nights(input.campgroundId(), id);
        if (nights == null) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        if (ChronoUnit.DAYS.between(input.validFrom(), input.validTo()) + 1 < nights) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "有效期不足以覆盖套餐住宿晚数");
        }
        if (offers.update(id, input) != 1) {
            throw new BusinessException(ErrorCode.PRICE_CHANGED, "套餐已被修改，请刷新后重新编辑");
        }
    }
}
