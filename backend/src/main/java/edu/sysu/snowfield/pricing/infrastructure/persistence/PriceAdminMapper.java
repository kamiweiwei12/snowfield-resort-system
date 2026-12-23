package edu.sysu.snowfield.pricing.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.*;
import edu.sysu.snowfield.pricing.application.PriceAdminPort;
import edu.sysu.snowfield.pricing.application.PriceRuleInput;

@Mapper
public interface PriceAdminMapper extends PriceAdminPort {
    @Select("SELECT count(*) FROM price_rule WHERE campground_id=#{camp}")
    long count(long camp);

    @Select("""
            SELECT price_rule_id::text AS id, campground_id::text, resource_type_id::text,
                   stay_mode, rule_type, operation, value::text, priority, valid_from, valid_to,
                   enabled, description,
                   (SELECT string_agg(weekday::text, ',' ORDER BY weekday)
                      FROM price_rule_weekday w WHERE w.price_rule_id=r.price_rule_id) AS weekdays,
                   (SELECT string_agg(service_date::text, ',' ORDER BY service_date)
                      FROM price_rule_date d WHERE d.price_rule_id=r.price_rule_id) AS dates
            FROM price_rule r WHERE campground_id=#{camp}
            ORDER BY priority DESC, price_rule_id DESC LIMIT #{size} OFFSET #{offset}
            """)
    List<RuleRow> list(@Param("camp") long camp, @Param("size") int size, @Param("offset") long offset);

    @Select("SELECT campground_id FROM campground WHERE campground_id=#{camp} FOR UPDATE")
    Long lockCamp(long camp);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM resource_type t JOIN resource_type_stay_mode m USING(resource_type_id)
                WHERE t.campground_id=#{camp} AND (CAST(#{type} AS bigint) IS NULL OR t.resource_type_id=#{type})
                  AND (CAST(#{mode} AS text) IS NULL OR m.stay_mode=#{mode}))
            """)
    boolean supports(@Param("camp") long camp, @Param("type") Long type, @Param("mode") String mode);

    @Select(value = """
            INSERT INTO price_rule(campground_id, resource_type_id, stay_mode, rule_type, operation,
                                   value, priority, valid_from, valid_to, enabled, description)
            VALUES (#{campgroundId}, #{resourceTypeId}, #{stayMode}, #{ruleType}, #{operation},
                    CAST(#{value} AS numeric), #{priority}, #{validFrom}, #{validTo}, #{enabled}, #{description})
            RETURNING price_rule_id
            """, affectData = true)
    long insert(PriceRuleInput rule);

    @Update("""
            UPDATE price_rule SET resource_type_id=#{r.resourceTypeId}, stay_mode=#{r.stayMode},
                rule_type=#{r.ruleType}, operation=#{r.operation}, value=CAST(#{r.value} AS numeric),
                priority=#{r.priority}, valid_from=#{r.validFrom}, valid_to=#{r.validTo},
                enabled=#{r.enabled}, description=#{r.description}, updated_at=now()
            WHERE price_rule_id=#{id} AND campground_id=#{r.campgroundId}
            """)
    int replace(@Param("id") long id, @Param("r") PriceRuleInput rule);

    @Delete("DELETE FROM price_rule_weekday WHERE price_rule_id=#{id}")
    void clearWeekdays(long id);

    @Delete("DELETE FROM price_rule_date WHERE price_rule_id=#{id}")
    void clearDates(long id);

    @Insert("INSERT INTO price_rule_weekday(price_rule_id, weekday) VALUES (#{id}, #{day})")
    void addWeekday(@Param("id") long id, @Param("day") int day);

    @Insert("INSERT INTO price_rule_date(price_rule_id, service_date) VALUES (#{id}, #{date})")
    void addDate(@Param("id") long id, @Param("date") LocalDate date);

    // 两个边界之间匹配集合按周重复；指定日及其次日也是边界。只检查每段的首周。
    @Select("""
            WITH rules AS (SELECT * FROM price_rule WHERE campground_id=#{camp} AND enabled),
            special AS (SELECT service_date FROM price_rule_date JOIN rules USING(price_rule_id)),
            boundaries(day) AS (
                SELECT valid_from FROM rules UNION SELECT valid_to + 1 FROM rules
                UNION SELECT service_date FROM special UNION SELECT service_date + 1 FROM special
            ), days AS (SELECT DISTINCT day + n AS d FROM boundaries CROSS JOIN generate_series(0,6) n),
            candidates AS (
                SELECT d, t.resource_type_id, m.stay_mode,
                       rank() OVER (PARTITION BY d, t.resource_type_id, m.stay_mode ORDER BY r.priority DESC) AS pos
                FROM rules r JOIN days ON d BETWEEN r.valid_from AND r.valid_to
                JOIN resource_type t ON t.campground_id=r.campground_id
                    AND (r.resource_type_id IS NULL OR r.resource_type_id=t.resource_type_id)
                JOIN resource_type_stay_mode m ON m.resource_type_id=t.resource_type_id
                    AND (r.stay_mode IS NULL OR r.stay_mode=m.stay_mode)
                WHERE (NOT EXISTS (SELECT 1 FROM price_rule_weekday w WHERE w.price_rule_id=r.price_rule_id)
                    OR EXISTS (SELECT 1 FROM price_rule_weekday w WHERE w.price_rule_id=r.price_rule_id
                               AND w.weekday=extract(isodow FROM d)))
                  AND (NOT EXISTS (SELECT 1 FROM price_rule_date s WHERE s.price_rule_id=r.price_rule_id)
                    OR EXISTS (SELECT 1 FROM price_rule_date s WHERE s.price_rule_id=r.price_rule_id
                               AND s.service_date=d))
            )
            SELECT EXISTS (SELECT 1 FROM candidates WHERE pos=1
                           GROUP BY d, resource_type_id, stay_mode HAVING count(*)>1)
            """)
    boolean conflict(long camp);
}
