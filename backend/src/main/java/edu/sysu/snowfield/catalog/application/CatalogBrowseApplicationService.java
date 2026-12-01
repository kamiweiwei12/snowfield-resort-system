package edu.sysu.snowfield.catalog.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;

@Service
public class CatalogBrowseApplicationService {

    private final CatalogBrowsePort catalog;

    public CatalogBrowseApplicationService(CatalogBrowsePort catalog) {
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public List<CatalogBrowsePort.CampgroundView> campgrounds() {
        return catalog.findCampgrounds();
    }

    @Transactional(readOnly = true)
    public List<CatalogBrowsePort.ResourceTypeView> resourceTypes(long campgroundId) {
        if (campgroundId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "campgroundId必须是正整数ID");
        }
        return catalog.findResourceTypes(campgroundId);
    }

    @Transactional(readOnly = true)
    public CatalogBrowsePort.ResourceView resource(long resourceUnitId) {
        if (resourceUnitId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "资源ID必须是正整数ID");
        }
        return catalog.findResource(resourceUnitId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
