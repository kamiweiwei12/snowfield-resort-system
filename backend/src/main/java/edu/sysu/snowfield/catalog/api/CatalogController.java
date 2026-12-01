package edu.sysu.snowfield.catalog.api;

import java.util.List;

import jakarta.validation.constraints.Positive;

import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.sysu.snowfield.catalog.application.CatalogBrowseApplicationService;
import edu.sysu.snowfield.catalog.application.CatalogBrowsePort;
import edu.sysu.snowfield.common.web.ApiResponse;

@Validated
@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class CatalogController {

    private final CatalogBrowseApplicationService catalog;

    public CatalogController(CatalogBrowseApplicationService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/campgrounds")
    public ApiResponse<List<CampgroundResponse>> campgrounds() {
        return ApiResponse.ok(catalog.campgrounds().stream().map(CatalogController::campground).toList());
    }

    @GetMapping("/resource-types")
    public ApiResponse<List<ResourceTypeResponse>> resourceTypes(
            @RequestParam @Positive long campgroundId) {
        return ApiResponse.ok(catalog.resourceTypes(campgroundId).stream()
                .map(CatalogController::resourceType).toList());
    }

    @GetMapping("/resources/{resourceUnitId}")
    public ApiResponse<ResourceResponse> resource(@PathVariable long resourceUnitId) {
        return ApiResponse.ok(resource(catalog.resource(resourceUnitId)));
    }

    private static CampgroundResponse campground(CatalogBrowsePort.CampgroundView value) {
        return new CampgroundResponse(Long.toString(value.id()), value.code(), value.name(),
                value.timezone(), value.currency());
    }

    static ResourceTypeResponse resourceType(CatalogBrowsePort.ResourceTypeView value) {
        return new ResourceTypeResponse(Long.toString(value.id()), Long.toString(value.campgroundId()),
                value.code(), value.name(), value.kind(), value.baseCapacity(), value.basePrice().toPlainString(),
                value.stayModes());
    }

    private static ResourceResponse resource(CatalogBrowsePort.ResourceView value) {
        return new ResourceResponse(Long.toString(value.id()), Long.toString(value.resourceTypeId()),
                Long.toString(value.campgroundId()), value.code(), value.name(), value.resourceTypeName(),
                value.kind(), value.capacity(), value.basePrice().toPlainString(), value.currency(),
                value.stayModes());
    }

    public record CampgroundResponse(String id, String code, String name, String timezone, String currency) {
    }

    public record ResourceTypeResponse(String id, String campgroundId, String code, String name, String kind,
                                       int baseCapacity, String basePrice, List<String> stayModes) {
    }

    public record ResourceResponse(String id, String resourceTypeId, String campgroundId, String code,
                                   String name, String resourceTypeName, String kind, int capacity,
                                   String basePrice, String currency, List<String> stayModes) {
    }
}
