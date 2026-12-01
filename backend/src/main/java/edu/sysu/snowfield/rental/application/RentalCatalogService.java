package edu.sysu.snowfield.rental.application;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;

/** 装备目录用例。 */
@Service
public class RentalCatalogService {

    private final RentalCatalogPort catalog;

    public RentalCatalogService(RentalCatalogPort catalog) {
        this.catalog = catalog;
    }

    public List<RentalCatalogPort.EquipmentModelView> models(long campgroundId,
                                                              OffsetDateTime from, OffsetDateTime to) {
        if (campgroundId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "campgroundId 必须为正整数");
        }
        if (from == null || to == null || !to.isAfter(from)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "查询区间无效");
        }
        return catalog.findModels(campgroundId, from, to);
    }
}
