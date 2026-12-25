package edu.sysu.snowfield.pricing.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface OfferPort {
    record Offer(long id, long campgroundId, String code, String name, String description,
                 int stayNights, String pricingMode, BigDecimal pricingValue, LocalDate validFrom, LocalDate validTo) {}
    record Component(long id, String itemType, int quantity, Long resourceTypeId,
                     Long skiProductId, Long equipmentModelId) {}

    List<Offer> available(long camp, LocalDate arrival);
    Offer findOffer(long id, boolean locking);
    List<Component> components(long id, boolean locking);
}
