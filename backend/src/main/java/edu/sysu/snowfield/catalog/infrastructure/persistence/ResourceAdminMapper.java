package edu.sysu.snowfield.catalog.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.util.List;

import edu.sysu.snowfield.catalog.application.ResourceAdminPort;
import org.apache.ibatis.annotations.*;

@Mapper
public interface ResourceAdminMapper extends ResourceAdminPort {
    String UNITS = """
            FROM resource_unit u JOIN resource_type t USING (resource_type_id)
            WHERE t.campground_id=#{campgroundId}
            """;

    @Select("SELECT count(*) " + UNITS)
    long count(long campgroundId);

    @Select("""
            SELECT u.resource_unit_id::text AS id, u.resource_type_id::text AS resource_type_id,
                   t.name AS type_name, u.code, u.name, u.capacity, u.status
            """ + UNITS + " ORDER BY u.resource_unit_id LIMIT #{limit} OFFSET #{offset}")
    List<UnitView> units(@Param("campgroundId") long campgroundId, @Param("limit") int limit,
                         @Param("offset") long offset);

    @Select("SELECT status FROM resource_unit WHERE resource_unit_id=#{id}")
    String status(long id);

    @Select("SELECT status FROM resource_unit WHERE resource_unit_id=#{id} FOR UPDATE")
    String lock(long id);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM lodging_reservation
                WHERE resource_unit_id=#{id} AND occupancy_status IN ('HELD','CONFIRMED','IN_USE')
                  AND stay_period && tstzrange(now(), NULL, '[)'))
            """)
    boolean occupied(long id);

    @Update("UPDATE resource_unit SET status=#{status}, updated_at=now() WHERE resource_unit_id=#{id}")
    void updateStatus(@Param("id") long id, @Param("status") String status);

    @Select("""
            SELECT 'LODGING' AS source, r.occupancy_status AS status, lower(r.stay_period) AS start_at,
                   upper(r.stay_period) AS end_at, i.order_id::text AS order_id
            FROM lodging_reservation r JOIN order_item i USING (order_item_id)
            WHERE r.resource_unit_id=#{id} AND r.occupancy_status IN ('HELD','CONFIRMED','IN_USE')
              AND r.stay_period && tstzrange(#{start}, #{end}, '[)')
            UNION ALL
            SELECT 'MAINTENANCE', status, lower(period), upper(period), NULL
            FROM resource_maintenance WHERE resource_unit_id=#{id} AND status IN ('OPEN','IN_PROGRESS')
              AND period && tstzrange(#{start}, #{end}, '[)')
            ORDER BY start_at, end_at, source
            """)
    List<Interval> calendar(@Param("id") long id, @Param("start") OffsetDateTime start,
                            @Param("end") OffsetDateTime end);
}
