package edu.sysu.snowfield.catalog.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.catalog.application.CatalogBrowsePort;

@Component
public class CatalogBrowseAdapter implements CatalogBrowsePort {

    private final CatalogBrowseMapper mapper;

    public CatalogBrowseAdapter(CatalogBrowseMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<CampgroundView> findCampgrounds() {
        return mapper.findCampgrounds().stream()
                .map(row -> new CampgroundView(row.campgroundId(), row.code(), row.name(),
                        row.timezone(), row.currency()))
                .toList();
    }

    @Override
    public List<ResourceTypeView> findResourceTypes(long campgroundId) {
        return mapper.findResourceTypes(campgroundId).stream()
                .map(row -> new ResourceTypeView(row.resourceTypeId(), row.campgroundId(), row.code(), row.name(),
                        row.kind(), row.baseCapacity(), row.basePrice(), mapper.findStayModes(row.resourceTypeId())))
                .toList();
    }

    @Override
    public Optional<ResourceView> findResource(long resourceUnitId) {
        return Optional.ofNullable(mapper.findResource(resourceUnitId)).map(this::resource);
    }

    @Override
    public List<ResourceView> findCandidates(long campgroundId, String stayMode, int guestCount,
                                             String resourceKind) {
        return mapper.findCandidates(campgroundId, stayMode, guestCount, resourceKind).stream()
                .map(this::resource)
                .toList();
    }

    private ResourceView resource(CatalogBrowseMapper.ResourceRow row) {
        return new ResourceView(row.resourceUnitId(), row.resourceTypeId(), row.campgroundId(), row.code(),
                row.name(), row.resourceTypeName(), row.kind(), row.capacity(), row.basePrice(), row.currency(),
                mapper.findStayModes(row.resourceTypeId()));
    }
}
