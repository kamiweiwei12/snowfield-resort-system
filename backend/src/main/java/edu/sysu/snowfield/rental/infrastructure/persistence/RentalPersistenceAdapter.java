package edu.sysu.snowfield.rental.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.rental.application.RentalCatalogPort;
import edu.sysu.snowfield.rental.application.RentalFulfillmentPort;
import edu.sysu.snowfield.rental.application.RentalReservationPort;

/** 装备持久化适配器。 */
@Component
public class RentalPersistenceAdapter implements RentalReservationPort, RentalFulfillmentPort, RentalCatalogPort {

    private final RentalMapper mapper;

    public RentalPersistenceAdapter(RentalMapper mapper) {
        this.mapper = mapper;
    }

    // ---- RentalReservationPort ----

    @Override
    public Optional<EquipmentModel> findModel(long modelId) {
        return Optional.ofNullable(mapper.findModel(modelId));
    }

    @Override
    public Optional<EquipmentModel> lockModel(long modelId) {
        return Optional.ofNullable(mapper.lockModel(modelId));
    }

    @Override
    public OffsetDateTime databaseTime() {
        return mapper.databaseTime();
    }

    @Override
    public boolean canIssue(Rental rental) {
        if ("BULK".equals(rental.trackingMode())) {
            mapper.lockStock(rental.modelId());
            return mapper.bulkTotalMinusMaintenance(rental.modelId())
                    - mapper.outstandingQuantity(rental.modelId()) >= rental.quantity();
        }
        return "ASSET".equals(rental.trackingMode())
                && mapper.issuableAssets(rental.rentalId(), rental.modelId()) == rental.quantity();
    }

    @Override
    public int overlappingReserved(long modelId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.overlappingReserved(modelId, from, to);
    }

    @Override
    public void lockStock(long modelId) {
        mapper.lockStock(modelId);
    }

    @Override
    public int bulkTotalMinusMaintenance(long modelId) {
        return mapper.bulkTotalMinusMaintenance(modelId);
    }

    @Override
    public int countAvailableAssets(long modelId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.countAvailableAssets(modelId, from, to);
    }

    @Override
    public boolean hasActiveMaintenanceOverlap(long assetId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.hasActiveMaintenanceOverlap(assetId, from, to);
    }

    @Override
    public Optional<Long> findAvailableAsset(long modelId, OffsetDateTime from, OffsetDateTime to) {
        return Optional.ofNullable(mapper.findAvailableAsset(modelId, from, to));
    }

    @Override
    public long createRental(NewRental rental) {
        RentalMapper.RentalInsert insert = new RentalMapper.RentalInsert(
                rental.orderItemId(), rental.modelId(), rental.from(), rental.to(),
                rental.quantity(), rental.status());
        mapper.insertRental(insert);
        if (insert.getRentalId() != 0) {
            return insert.getRentalId();
        }
        Long id = mapper.findRentalIdByItem(rental.orderItemId());
        if (id == null) {
            throw new IllegalStateException("装备租赁写入后无法读取主键");
        }
        return id;
    }

    @Override
    public void bindAsset(long rentalId, long assetId, OffsetDateTime from, OffsetDateTime to, String status) {
        mapper.bindAsset(rentalId, assetId, from, to, status);
    }

    @Override
    public void recordMovement(NewMovement movement) {
        mapper.recordMovement(movement);
    }

    @Override
    public int releaseForOrder(long orderId) {
        List<Long> rentalIds = mapper.findActiveRentalsForOrder(orderId);
        for (long rentalId : rentalIds) {
            RentalMapper.RentalSummary summary = mapper.findRentalSummary(rentalId);
            mapper.updateRentalAssetStatus(rentalId, "CANCELLED");
            mapper.updateRental(rentalId, "CANCELLED", null, null, null);
            mapper.recordMovement(new NewMovement(summary.modelId(), null, null,
                    "RELEASE", summary.quantity(), null, "ORDER_CANCELLED"));
        }
        return rentalIds.size();
    }

    // ---- RentalFulfillmentPort ----

    @Override
    public Optional<Asset> findAsset(long assetId) {
        RentalMapper.AssetRow row = mapper.findAsset(assetId);
        return row == null ? Optional.empty() : Optional.of(new Asset(row.assetId(), row.modelId(), row.status()));
    }

    @Override
    public Optional<Asset> findAssetForUpdate(long assetId) {
        RentalMapper.AssetRow row = mapper.findAssetForUpdate(assetId);
        return row == null ? Optional.empty() : Optional.of(new Asset(row.assetId(), row.modelId(), row.status()));
    }

    @Override
    public Optional<Rental> findRentalForUpdate(long rentalId) {
        if (mapper.lockOrderForRental(rentalId) == null) return Optional.empty();
        return toRental(mapper.findRentalForUpdate(rentalId));
    }

    @Override
    public Optional<Rental> findRental(long rentalId) {
        return toRental(mapper.findRental(rentalId));
    }

    @Override
    public List<Long> findAssetIds(long rentalId) {
        return mapper.findAssetIds(rentalId);
    }

    @Override
    public List<Long> findRentalByAssetInPeriod(long assetId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.findRentalByAssetInPeriod(assetId, from, to);
    }

    @Override
    public int updateRental(long rentalId, String status, OffsetDateTime pickedUpAt,
                            OffsetDateTime returnedAt, OffsetDateTime overdueAt) {
        return mapper.updateRental(rentalId, status, pickedUpAt, returnedAt, overdueAt);
    }

    @Override
    public int updateRentalAssetStatus(long rentalId, String status) {
        return mapper.updateRentalAssetStatus(rentalId, status);
    }

    @Override
    public long createMaintenance(long assetId, OffsetDateTime from, OffsetDateTime to,
                                  String description, java.math.BigDecimal cost) {
        RentalMapper.MaintenanceInsert insert = new RentalMapper.MaintenanceInsert(
                assetId, from, to, description, cost);
        mapper.insertMaintenance(insert);
        return insert.getMaintenanceId();
    }

    @Override
    public Optional<Maintenance> findMaintenance(long maintenanceId) {
        return toMaintenance(mapper.findMaintenance(maintenanceId));
    }

    @Override
    public Optional<Maintenance> findMaintenanceForUpdate(long maintenanceId) {
        return toMaintenance(mapper.findMaintenanceForUpdate(maintenanceId));
    }

    @Override
    public int completeMaintenance(long maintenanceId) {
        return mapper.completeMaintenance(maintenanceId);
    }

    @Override
    public int countOtherActiveMaintenance(long assetId, long excludedMaintenanceId) {
        return mapper.countOtherActiveMaintenance(assetId, excludedMaintenanceId);
    }

    @Override
    public int updateAssetStatus(long assetId, String status) {
        return mapper.updateAssetStatus(assetId, status);
    }

    @Override
    public boolean assetBelongsToModel(long assetId, long modelId) {
        return mapper.assetBelongsToModel(assetId, modelId);
    }

    @Override
    public List<Long> lockDuePickups(int limit) {
        return mapper.lockDuePickups(limit);
    }

    // ---- RentalCatalogPort ----

    @Override
    public List<EquipmentModelView> findModels(long campgroundId, OffsetDateTime from, OffsetDateTime to) {
        return mapper.findModels(campgroundId, from, to).stream()
                .map(row -> new EquipmentModelView(row.modelId(), row.campgroundId(), row.code(), row.name(),
                        row.trackingMode(), row.rentalPrice(), row.depositAmount(),
                        row.availableQuantity(), row.status()))
                .toList();
    }

    private static Optional<Rental> toRental(RentalMapper.RentalRow row) {
        return row == null ? Optional.empty()
                : Optional.of(new Rental(row.rentalId(), row.orderItemId(), row.modelId(), row.modelName(), row.trackingMode(),
                        row.startAt(), row.endAt(), row.quantity(), row.status(),
                        row.pickedUpAt(), row.overdueAt(), row.returnedAt(),
                        row.orderStatus(), row.orderItemStatus()));
    }

    private static Optional<Maintenance> toMaintenance(RentalMapper.MaintenanceRow row) {
        return row == null ? Optional.empty()
                : Optional.of(new Maintenance(row.maintenanceId(), row.assetId(), row.modelId(), row.status()));
    }
}
