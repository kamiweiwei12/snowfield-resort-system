package edu.sysu.snowfield.catalog.api;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.OffsetDateTime;
import java.util.List;
import jakarta.validation.Valid;
import edu.sysu.snowfield.catalog.application.ResourceAdminPort;
import edu.sysu.snowfield.catalog.application.ResourceAdminService;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/resources")
public class AdminResourceController {
    private final ResourceAdminService service;

    public AdminResourceController(ResourceAdminService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<ResourceAdminPort.UnitView>> list(@RequestParam @Positive long campgroundId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.list(campgroundId, page, size));
    }

    @GetMapping("/{id}/calendar")
    public ApiResponse<List<ResourceAdminPort.Interval>> calendar(@PathVariable @Positive long id,
            @RequestParam OffsetDateTime startAt, @RequestParam OffsetDateTime endAt) {
        return ApiResponse.ok(service.calendar(id, startAt, endAt));
    }

    public record StatusChange(@NotNull @Pattern(regexp = "ACTIVE|INACTIVE|MAINTENANCE") String status) {}

    @PatchMapping("/{id}/status")
    public ApiResponse<StatusChange> update(@PathVariable @Positive long id, @Valid @RequestBody StatusChange change) {
        service.update(id, change.status());
        return ApiResponse.ok(change);
    }
}
