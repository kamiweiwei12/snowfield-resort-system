package edu.sysu.snowfield.pricing.infrastructure.persistence;

import edu.sysu.snowfield.pricing.application.PackageAdminPort;
import edu.sysu.snowfield.pricing.application.PackageUpdate;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PackageAdminMapper extends PackageAdminPort {
    String SCOPE = " WHERE campground_id = #{camp} AND pricing_mode = 'DISCOUNT_RATE' AND stay_nights IS NOT NULL ";

    @Select("SELECT count(*) FROM package_offer" + SCOPE)
    long count(@Param("camp") long camp);

    @Select("""
            SELECT package_offer_id::text, campground_id::text, code, name, stay_nights,
                   pricing_value::text, valid_from, valid_to, enabled, updated_at
            FROM package_offer
            """ + SCOPE + "ORDER BY package_offer_id LIMIT #{size} OFFSET #{offset}")
    List<Row> list(@Param("camp") long camp, @Param("size") int size, @Param("offset") long offset);

    @Select("SELECT stay_nights FROM package_offer" + SCOPE + "AND package_offer_id = #{id} FOR UPDATE")
    Integer nights(@Param("camp") long camp, @Param("id") long id);

    @Update("""
            UPDATE package_offer SET pricing_value = CAST(#{input.pricingValue} AS numeric),
                   valid_from = #{input.validFrom}, valid_to = #{input.validTo}, enabled = #{input.enabled},
                   updated_at = greatest(clock_timestamp(), updated_at + interval '1 microsecond')
            WHERE package_offer_id = #{id} AND campground_id = #{input.campgroundId}
              AND updated_at = #{input.updatedAt}
            """)
    int update(@Param("id") long id, @Param("input") PackageUpdate input);
}
