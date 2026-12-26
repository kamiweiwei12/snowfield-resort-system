package edu.sysu.snowfield.rental.infrastructure.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import edu.sysu.snowfield.rental.application.EquipmentDeskPort;

@Mapper
public interface EquipmentDeskMapper extends EquipmentDeskPort {
    String RENTAL = """
            FROM equipment_rental r JOIN equipment_model m USING(model_id)
            JOIN order_item i USING(order_item_id) JOIN customer_order o USING(order_id)
            WHERE (CAST(#{filter} AS text) IS NULL OR o.order_no=#{filter})
            """;

    @Select("SELECT count(*) " + RENTAL)
    long countRental(@Param("filter") String filter);

    @Select("""
            SELECT r.rental_id::text AS id, o.order_id::text, o.order_no, m.name AS model_name,
                   m.tracking_mode, r.quantity, r.status, o.status AS order_status, i.status AS item_status,
                   lower(r.rental_period) AS start_at, upper(r.rental_period) AS end_at,
                   (SELECT string_agg(a.asset_code, '、' ORDER BY a.asset_code)
                    FROM equipment_rental_asset ra JOIN equipment_asset a USING(asset_id)
                    WHERE ra.rental_id=r.rental_id) AS asset_labels
            """ + RENTAL + " ORDER BY r.rental_id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Rental> rentals(@Param("filter") String filter, @Param("limit") int limit,
                         @Param("offset") long offset);

    String ASSET = """
            FROM equipment_asset a JOIN equipment_model m USING(model_id)
            WHERE (CAST(#{filter} AS text) IS NULL OR a.asset_code=#{filter})
            """;

    @Select("SELECT count(*) " + ASSET)
    long countAsset(@Param("filter") String filter);

    @Select("""
            SELECT a.asset_id::text AS id, a.asset_code, m.name AS model_name, a.status
            """ + ASSET + " ORDER BY a.asset_id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Asset> assets(@Param("filter") String filter, @Param("limit") int limit,
                         @Param("offset") long offset);

    String REPAIR = """
            FROM equipment_maintenance x JOIN equipment_asset a USING(asset_id)
            JOIN equipment_model m USING(model_id)
            WHERE (CAST(#{filter} AS text) IS NULL OR a.asset_code=#{filter})
            """;

    @Select("SELECT count(*) " + REPAIR)
    long countRepair(@Param("filter") String filter);

    @Select("""
            SELECT x.maintenance_id::text AS id, a.asset_code, m.name AS model_name, x.status,
                   lower(x.period) AS start_at, upper(x.period) AS end_at, x.description, x.cost::text
            """ + REPAIR + " ORDER BY x.maintenance_id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Repair> maintenance(@Param("filter") String filter, @Param("limit") int limit,
                         @Param("offset") long offset);
}
