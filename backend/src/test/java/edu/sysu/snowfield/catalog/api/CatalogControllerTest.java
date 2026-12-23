package edu.sysu.snowfield.catalog.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import edu.sysu.snowfield.catalog.application.CatalogBrowseApplicationService;
import edu.sysu.snowfield.catalog.application.CatalogBrowsePort;
import edu.sysu.snowfield.common.web.GlobalExceptionHandler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogControllerTest {

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new CatalogController(new CatalogBrowseApplicationService(new TestCatalog())))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void resourceTypes_withoutCampgroundId_returnsValidationFailure() throws Exception {
        mvc.perform(get("/api/v1/resource-types"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("campgroundId"));
    }

    @Test
    void resourceTypes_withCampgroundId_stillReturnsResults() throws Exception {
        mvc.perform(get("/api/v1/resource-types").param("campgroundId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].campgroundId").value("1"))
                .andExpect(jsonPath("$.data[0].code").value("cabin"));
    }

    private static class TestCatalog implements CatalogBrowsePort {

        @Override
        public List<ResourceTypeView> findResourceTypes(long campgroundId) {
            return List.of(new ResourceTypeView(2L, campgroundId, "cabin", "木屋", "CABIN",
                    2, new BigDecimal("300.00"), List.of("OVERNIGHT")));
        }

        @Override
        public List<CampgroundView> findCampgrounds() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<ResourceView> findResource(long resourceUnitId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ResourceView> findCandidates(long campgroundId, String stayMode, int guestCount, String resourceKind) {
            throw new UnsupportedOperationException();
        }
    }
}
