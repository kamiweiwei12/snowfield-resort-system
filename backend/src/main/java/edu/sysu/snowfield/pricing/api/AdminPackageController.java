package edu.sysu.snowfield.pricing.api;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import edu.sysu.snowfield.pricing.application.PackageAdminPort;
import edu.sysu.snowfield.pricing.application.PackageAdminService;
import edu.sysu.snowfield.pricing.application.PackageUpdate;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/packages")
public class AdminPackageController {
    private final PackageAdminService service;

    public AdminPackageController(PackageAdminService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<PackageAdminPort.Row>> list(@RequestParam @Positive long campgroundId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.list(campgroundId, page, size));
    }

    public record SavedPackage(String id) {}

    @PutMapping("/{id}")
    public ApiResponse<SavedPackage> update(@PathVariable @Positive long id, @Valid @RequestBody PackageUpdate input) {
        service.update(id, input);
        return ApiResponse.ok(new SavedPackage(Long.toString(id)));
    }
}
