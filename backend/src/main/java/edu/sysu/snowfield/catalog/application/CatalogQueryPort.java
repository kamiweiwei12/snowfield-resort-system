package edu.sysu.snowfield.catalog.application;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * catalog 模块对外的查询端口（由 infrastructure 实现）。
 */
public interface CatalogQueryPort {

    void lockForBooking(long resourceUnitId);

    /** 按资源单元取快照；资源不存在或已停用时返回 empty。 */
    Optional<ResourceSnapshot> findResourceUnit(long resourceUnitId);

    /** 校验资源类型是否支持请求的住宿模式。 */
    boolean supportsStayMode(long resourceTypeId, String stayMode);

    /** 请求区间是否与 OPEN/IN_PROGRESS 维修记录重叠。 */
    boolean hasActiveMaintenanceOverlap(long resourceUnitId,
                                        OffsetDateTime startAt,
                                        OffsetDateTime endAt);

    /**
     * D-008 开放规则：OVERNIGHT 校验到店日入住时刻；DAY_PASS 校验同一业务日完整区间。
     * 无匹配规则、关闭规则或最高优先级并列均返回 false。
     */
    boolean isOpenForStay(long resourceUnitId,
                          String stayMode,
                          OffsetDateTime startAt,
                          OffsetDateTime endAt);
}
