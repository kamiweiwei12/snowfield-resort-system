package edu.sysu.snowfield.pricing.api;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import edu.sysu.snowfield.pricing.application.PriceAdminService;
import edu.sysu.snowfield.pricing.application.PriceRuleInput;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/price-rules")
public class AdminPriceController {
    private final PriceAdminService service;

    public AdminPriceController(PriceAdminService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<PriceAdminService.RuleView>> list(@RequestParam @Positive long campgroundId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.list(campgroundId, page, size));
    }

    public record SavedRule(String id) {}

    @PostMapping
    public ApiResponse<SavedRule> create(@Valid @RequestBody PriceRuleInput rule) {
        return ApiResponse.ok(new SavedRule(service.save(null, rule)));
    }

    @PutMapping("/{id}")
    public ApiResponse<SavedRule> update(@PathVariable @Positive long id, @Valid @RequestBody PriceRuleInput rule) {
        return ApiResponse.ok(new SavedRule(service.save(id, rule)));
    }
}
