package edu.sysu.snowfield.rental.api;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.rental.api.RentalApiDtos.EquipmentModelResponse;
import edu.sysu.snowfield.rental.api.RentalApiDtos.EquipmentRentalResponse;
import edu.sysu.snowfield.rental.api.RentalApiDtos.MaintenanceRequest;
import edu.sysu.snowfield.rental.api.RentalApiDtos.MaintenanceResponse;
import edu.sysu.snowfield.rental.api.RentalApiDtos.PickupRequest;
import edu.sysu.snowfield.rental.api.RentalApiDtos.ReturnRequest;
import edu.sysu.snowfield.rental.application.RentalCatalogPort.EquipmentModelView;
import edu.sysu.snowfield.rental.application.RentalCatalogService;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort.Rental;
import edu.sysu.snowfield.rental.application.RentalFulfillmentService;

/** 装备公共目录与管理端履约端点。 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class RentalController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final RentalCatalogService catalogService;
    private final RentalFulfillmentService fulfillmentService;

    public RentalController(RentalCatalogService catalogService,
                            RentalFulfillmentService fulfillmentService) {
        this.catalogService = catalogService;
        this.fulfillmentService = fulfillmentService;
    }

    @GetMapping(value = "/equipment/models", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<List<EquipmentModelResponse>> models(
            @RequestParam long campgroundId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        return ApiResponse.ok(catalogService.models(campgroundId, from, to).stream()
                .map(view -> toResponse(view)).toList());
    }

    @PostMapping(value = "/admin/equipment/rentals/{id}/pickup",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<EquipmentRentalResponse> pickup(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
            @Valid @RequestBody(required = false) PickupRequest request,
            Authentication authentication) {
        return ApiResponse.ok(toResponse(fulfillmentService.pickup(id, operatorId(authentication))));
    }

    @PostMapping(value = "/admin/equipment/rentals/{id}/return",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<EquipmentRentalResponse> returnRental(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
            @Valid @RequestBody(required = false) ReturnRequest request,
            Authentication authentication) {
        RentalFulfillmentService.Damage damage = request == null || request.damage() == null
                ? null
                : new RentalFulfillmentService.Damage(
                        request.damage().description(), request.damage().cost());
        return ApiResponse.ok(toResponse(
                fulfillmentService.returnRental(id, operatorId(authentication), damage)));
    }

    @PostMapping(value = "/admin/equipment/assets/{id}/maintenance",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<MaintenanceResponse> maintenance(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
            @Valid @RequestBody MaintenanceRequest request,
            Authentication authentication) {
        long maintenanceId = fulfillmentService.createMaintenance(id, request.startAt(), request.endAt(),
                request.description(), request.cost(), operatorId(authentication));
        return ApiResponse.ok(new MaintenanceResponse(
                Long.toString(maintenanceId), Long.toString(id), "OPEN"));
    }

    @PostMapping(value = "/admin/equipment/maintenance/{id}/complete",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ApiResponse<MaintenanceResponse> completeMaintenance(
            @PathVariable long id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
            @Valid @RequestBody(required = false) PickupRequest request,
            Authentication authentication) {
        var completed = fulfillmentService.completeMaintenance(id, operatorId(authentication));
        return ApiResponse.ok(new MaintenanceResponse(
                Long.toString(completed.maintenanceId()), Long.toString(completed.assetId()),
                completed.status()));
    }

    private static long operatorId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    private EquipmentRentalResponse toResponse(Rental rental) {
        return new EquipmentRentalResponse(
                Long.toString(rental.rentalId()),
                Long.toString(rental.orderItemId()),
                Long.toString(rental.modelId()),
                rental.modelName(),
                rental.trackingMode(),
                new EquipmentRentalResponse.Period(rental.startAt(), rental.endAt()),
                rental.quantity(),
                rental.status(),
                rental.pickedUpAt(),
                rental.overdueAt(),
                rental.returnedAt(),
                fulfillmentService.assets(rental.rentalId()).stream()
                        .map(String::valueOf).toList());
    }

    private static EquipmentModelResponse toResponse(EquipmentModelView view) {
        return new EquipmentModelResponse(
                Long.toString(view.modelId()),
                Long.toString(view.campgroundId()),
                view.code(), view.name(), view.trackingMode(),
                view.rentalPrice().setScale(2).toPlainString(),
                view.depositAmount().setScale(2).toPlainString(),
                "CNY", view.availableQuantity(), view.status());
    }
}
