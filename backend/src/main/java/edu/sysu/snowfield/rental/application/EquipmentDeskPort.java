package edu.sysu.snowfield.rental.application;

import java.time.OffsetDateTime;
import java.util.List;

public interface EquipmentDeskPort {
    record Rental(String id, String orderId, String orderNo, String modelName,
                  String trackingMode, int quantity, String status, String orderStatus, String itemStatus,
                  OffsetDateTime startAt, OffsetDateTime endAt, String assetLabels) {}

    long countRental(String filter);
    List<Rental> rentals(String filter, int limit, long offset);

    record Asset(String id, String assetCode, String modelName, String status) {}

    long countAsset(String filter);
    List<Asset> assets(String filter, int limit, long offset);

    record Repair(String id, String assetCode, String modelName, String status, OffsetDateTime startAt,
                  OffsetDateTime endAt, String description, String cost) {}

    long countRepair(String filter);
    List<Repair> maintenance(String filter, int limit, long offset);
}
