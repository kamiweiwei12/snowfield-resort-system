package edu.sysu.snowfield.reporting.api;

import java.time.LocalDate;
import java.util.List;

import edu.sysu.snowfield.common.web.ApiResponse;
import edu.sysu.snowfield.reporting.application.OverviewPort;
import edu.sysu.snowfield.reporting.application.OverviewService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class OverviewController {
    private final OverviewService service;

    public OverviewController(OverviewService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/admin/statistics/overview")
    public ApiResponse<List<OverviewPort.Day>> overview(@RequestParam(required = false) LocalDate start,
                                                        @RequestParam(required = false) LocalDate end) {
        return ApiResponse.ok(service.overview(start, end));
    }
}
