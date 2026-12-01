package edu.sysu.snowfield.catalog.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** 公共目录与可用性候选资源的只读端口。 */
public interface CatalogBrowsePort {

    List<CampgroundView> findCampgrounds();

    List<ResourceTypeView> findResourceTypes(long campgroundId);

    Optional<ResourceView> findResource(long resourceUnitId);

    List<ResourceView> findCandidates(long campgroundId, String stayMode, int guestCount, String resourceKind);

    record CampgroundView(long id, String code, String name, String timezone, String currency) {
    }

    record ResourceTypeView(long id, long campgroundId, String code, String name, String kind,
                            int baseCapacity, BigDecimal basePrice, List<String> stayModes) {
    }

    record ResourceView(long id, long resourceTypeId, long campgroundId, String code, String name,
                        String resourceTypeName, String kind, int capacity, BigDecimal basePrice,
                        String currency, List<String> stayModes) {
    }
}
