package edu.sysu.snowfield.pricing.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import edu.sysu.snowfield.pricing.application.OfferPort;

@Mapper
public interface OfferMapper extends OfferPort {
    String ACTIVE = """
            SELECT package_offer_id, campground_id, code, name, description, stay_nights,
                   pricing_mode, pricing_value, valid_from, valid_to
            FROM package_offer
            WHERE enabled AND stay_nights IS NOT NULL AND pricing_mode = 'DISCOUNT_RATE'
            """;

    @Select(ACTIVE + """
            AND campground_id = #{camp} AND #{arrival} BETWEEN valid_from AND valid_to
            AND valid_to - #{arrival} >= stay_nights - 1
            ORDER BY package_offer_id
            """)
    List<Offer> available(@Param("camp") long camp, @Param("arrival") LocalDate arrival);

    @Select("<script>" + ACTIVE + " AND package_offer_id = #{id} <if test='locking'>FOR UPDATE</if></script>")
    Offer findOffer(@Param("id") long id, @Param("locking") boolean locking);

    @Select("""
            <script>
            SELECT package_component_id, item_type, quantity, resource_type_id, ski_product_id, equipment_model_id
            FROM package_component WHERE package_offer_id = #{id} ORDER BY package_component_id
            <if test="locking">FOR UPDATE</if>
            </script>
            """)
    List<Component> components(@Param("id") long id, @Param("locking") boolean locking);
}
