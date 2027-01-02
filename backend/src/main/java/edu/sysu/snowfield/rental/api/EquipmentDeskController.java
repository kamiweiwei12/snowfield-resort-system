package edu.sysu.snowfield.rental.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.common.web.PageResponse;
import edu.sysu.snowfield.rental.application.EquipmentDeskPort;
import edu.sysu.snowfield.rental.application.EquipmentDeskService;

@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/v1/admin/equipment")
public class EquipmentDeskController {
    private final EquipmentDeskService service;

    public EquipmentDeskController(EquipmentDeskService service) {
        this.service = service;
    }

    @GetMapping("/rentals")
    public ApiResponse<PageResponse<EquipmentDeskPort.Rental>> rentals(
            @RequestParam(required = false) @Size(max = 64) String orderNo,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.rentals(orderNo, page, size));
    }

    @GetMapping("/assets")
    public ApiResponse<PageResponse<EquipmentDeskPort.Asset>> assets(
            @RequestParam(required = false) @Size(max = 64) String assetCode,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.assets(assetCode, page, size));
    }

    @GetMapping("/maintenance")
    public ApiResponse<PageResponse<EquipmentDeskPort.Repair>> maintenance(
            @RequestParam(required = false) @Size(max = 64) String assetCode,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(service.maintenance(assetCode, page, size));
    }
}
