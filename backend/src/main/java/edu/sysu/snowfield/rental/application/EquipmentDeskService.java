package edu.sysu.snowfield.rental.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import edu.sysu.snowfield.common.web.PageResponse;

@Service
@Transactional(readOnly = true)
public class EquipmentDeskService {
    private final EquipmentDeskPort port;

    public EquipmentDeskService(EquipmentDeskPort port) {
        this.port = port;
    }

    public PageResponse<EquipmentDeskPort.Rental> rentals(String orderNo, int page, int size) {
        long count = port.countRental(orderNo);
        return new PageResponse<>(page, size, count, (int) Math.ceil((double) count / size),
                port.rentals(orderNo, size, (long) page * size));
    }

    public PageResponse<EquipmentDeskPort.Asset> assets(String assetCode, int page, int size) {
        long count = port.countAsset(assetCode);
        return new PageResponse<>(page, size, count, (int) Math.ceil((double) count / size),
                port.assets(assetCode, size, (long) page * size));
    }

    public PageResponse<EquipmentDeskPort.Repair> maintenance(String assetCode, int page, int size) {
        long count = port.countRepair(assetCode);
        return new PageResponse<>(page, size, count, (int) Math.ceil((double) count / size),
                port.maintenance(assetCode, size, (long) page * size));
    }
}
