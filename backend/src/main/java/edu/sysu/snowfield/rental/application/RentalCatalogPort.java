package edu.sysu.snowfield.rental.application;

import java.time.OffsetDateTime;
import java.util.List;

/** 装备目录只读端口。 */
public interface RentalCatalogPort {

    List<EquipmentModelView> findModels(long campgroundId, OffsetDateTime from, OffsetDateTime to);

    record EquipmentModelView(long modelId, long campgroundId, String code, String name,
                              String trackingMode, java.math.BigDecimal rentalPrice,
                              java.math.BigDecimal depositAmount, int availableQuantity, String status) {
    }
}
