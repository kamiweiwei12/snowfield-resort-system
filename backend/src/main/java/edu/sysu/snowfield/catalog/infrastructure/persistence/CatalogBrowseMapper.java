package edu.sysu.snowfield.catalog.infrastructure.persistence;

import java.math.BigDecimal;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CatalogBrowseMapper {

    @Select("""
            SELECT campground_id, code, name, timezone, currency
            FROM campground WHERE status = 'ACTIVE' ORDER BY campground_id
            """)
    List<CampgroundRow> findCampgrounds();

    @Select("""
            SELECT resource_type_id, campground_id, code, name, kind, base_capacity, base_price
            FROM resource_type
            WHERE campground_id = #{campgroundId} AND status = 'ACTIVE'
            ORDER BY resource_type_id
            """)
    List<ResourceTypeRow> findResourceTypes(@Param("campgroundId") long campgroundId);

    @Select("""
            SELECT stay_mode FROM resource_type_stay_mode
            WHERE resource_type_id = #{resourceTypeId} ORDER BY stay_mode
            """)
    List<String> findStayModes(@Param("resourceTypeId") long resourceTypeId);

    @Select("""
            SELECT ru.resource_unit_id, rt.resource_type_id, rt.campground_id,
                   ru.code, ru.name, rt.name AS resource_type_name, rt.kind,
                   ru.capacity, rt.base_price, c.currency
            FROM resource_unit ru
            JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
            JOIN campground c ON c.campground_id = rt.campground_id
            WHERE ru.resource_unit_id = #{resourceUnitId}
              AND ru.status = 'ACTIVE' AND rt.status = 'ACTIVE' AND c.status = 'ACTIVE'
            """)
    ResourceRow findResource(@Param("resourceUnitId") long resourceUnitId);

    @Select("""
            SELECT ru.resource_unit_id, rt.resource_type_id, rt.campground_id,
                   ru.code, ru.name, rt.name AS resource_type_name, rt.kind,
                   ru.capacity, rt.base_price, c.currency
            FROM resource_unit ru
            JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
            JOIN campground c ON c.campground_id = rt.campground_id
            JOIN resource_type_stay_mode sm ON sm.resource_type_id = rt.resource_type_id
            WHERE rt.campground_id = #{campgroundId}
              AND sm.stay_mode = #{stayMode}
              AND ru.capacity >= #{guestCount}
              AND (CAST(#{resourceKind} AS varchar) IS NULL
                   OR rt.kind = CAST(#{resourceKind} AS varchar))
              AND ru.status = 'ACTIVE' AND rt.status = 'ACTIVE' AND c.status = 'ACTIVE'
            ORDER BY rt.resource_type_id, ru.resource_unit_id
            """)
    List<ResourceRow> findCandidates(@Param("campgroundId") long campgroundId,
                                     @Param("stayMode") String stayMode,
                                     @Param("guestCount") int guestCount,
                                     @Param("resourceKind") String resourceKind);

    record CampgroundRow(Long campgroundId, String code, String name, String timezone, String currency) {
    }

    record ResourceTypeRow(Long resourceTypeId, Long campgroundId, String code, String name, String kind,
                           Integer baseCapacity, BigDecimal basePrice) {
    }

    record ResourceRow(Long resourceUnitId, Long resourceTypeId, Long campgroundId, String code, String name,
                       String resourceTypeName, String kind, Integer capacity, BigDecimal basePrice,
                       String currency) {
    }
}
