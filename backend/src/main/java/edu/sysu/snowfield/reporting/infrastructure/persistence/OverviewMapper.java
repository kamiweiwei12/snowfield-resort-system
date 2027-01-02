package edu.sysu.snowfield.reporting.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;

import edu.sysu.snowfield.reporting.application.OverviewPort;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OverviewMapper extends OverviewPort {
    @Select("""
            WITH dates AS (
                SELECT CAST(#{start} AS date) + n AS day
                FROM generate_series(0, CAST(#{end} AS date) - CAST(#{start} AS date)) n
            ), days AS (
                SELECT day, tstzrange(day::timestamp AT TIME ZONE 'Asia/Shanghai',
                    (day+1)::timestamp AT TIME ZONE 'Asia/Shanghai','[)') AS span FROM dates
            ), sales AS (
                SELECT day, sum(orders) AS orders, sum(revenue) AS revenue
                FROM v_report_sales WHERE day BETWEEN #{start} AND #{end} GROUP BY day
            ), tickets AS (
                SELECT day, sum(booked) FILTER (WHERE kind <> 'LIFT_SLOT') AS ski_booked,
                       sum(used) FILTER (WHERE kind <> 'LIFT_SLOT') AS ski_used,
                       sum(booked) FILTER (WHERE kind = 'LIFT_SLOT') AS lift_booked,
                       sum(used) FILTER (WHERE kind = 'LIFT_SLOT') AS lift_used
                FROM v_report_sessions WHERE day BETWEEN #{start} AND #{end} GROUP BY day
            ), ranked AS (
                SELECT d.day, o.resource_unit_id, o.is_open,
                       rank() OVER (PARTITION BY d.day,o.resource_unit_id ORDER BY o.priority DESC) AS pos
                FROM days d JOIN v_report_open o ON d.day BETWEEN o.valid_from AND o.valid_to
                    AND o.weekday=extract(isodow FROM d.day)
                WHERE NOT EXISTS (SELECT 1 FROM v_report_repairs x
                    WHERE x.resource_unit_id=o.resource_unit_id AND x.period && d.span)
            ), supply AS (
                SELECT day, resource_unit_id FROM ranked WHERE pos=1
                GROUP BY day, resource_unit_id HAVING count(*)=1 AND bool_and(is_open)
                UNION
                SELECT day, resource_unit_id FROM days JOIN v_report_nights ON nights @> day
            ), times AS (
                SELECT day, actual, quantity, period * span AS clipped FROM days
                JOIN (SELECT true AS actual, quantity, period FROM v_report_rentals
                      UNION ALL SELECT false, quantity, period FROM v_report_capacity) q
                  ON period && span
            ), equipment AS (
                SELECT day, actual, round(sum(quantity * extract(epoch FROM upper(clipped)-lower(clipped)))) AS seconds
                FROM times GROUP BY day, actual
            )
            SELECT d.day AS date, coalesce(orders,0) AS orders,
                   coalesce(revenue,0)::numeric(30,2)::text AS revenue,
                   (SELECT count(DISTINCT resource_unit_id) FROM v_report_nights WHERE nights @> d.day) AS booked_nights,
                   (SELECT count(*) FROM supply s WHERE s.day=d.day) AS available_nights,
                   coalesce(ski_booked,0) AS ski_booked, coalesce(ski_used,0) AS ski_used,
                   coalesce(lift_booked,0) AS lift_booked, coalesce(lift_used,0) AS lift_used,
                   coalesce(r.seconds,0) AS rental_seconds, coalesce(c.seconds,0) AS capacity_seconds
            FROM days d LEFT JOIN sales USING(day) LEFT JOIN tickets USING(day)
            LEFT JOIN equipment r ON r.day=d.day AND r.actual
            LEFT JOIN equipment c ON c.day=d.day AND NOT c.actual
            ORDER BY d.day
            """)
    List<Day> daily(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
