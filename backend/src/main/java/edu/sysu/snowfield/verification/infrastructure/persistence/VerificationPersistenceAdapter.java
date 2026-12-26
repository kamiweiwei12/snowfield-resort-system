package edu.sysu.snowfield.verification.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.verification.application.VerificationIssuePort;
import edu.sysu.snowfield.verification.application.VerificationWritePort;

/** 持久化适配器：把领域端口翻译为 VerificationMapper 调用。 */
@Component
public class VerificationPersistenceAdapter implements VerificationWritePort {

    private final VerificationMapper mapper;

    public VerificationPersistenceAdapter(VerificationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<VerificationToken> findTokenByHashForUpdate(String tokenHash) {
        if (mapper.lockOrderForToken(tokenHash) == null) return Optional.empty();
        VerificationMapper.VerificationTokenRow row = mapper.findTokenByHashForUpdate(tokenHash);
        return row == null ? Optional.empty()
                : Optional.of(new VerificationToken(row.tokenId(), row.orderItemId(), row.status(),
                        row.itemType(), row.liftSlotId(), row.validFrom(), row.validUntil()));
    }

    @Override
    public Optional<VerificationEvent> findEvent(long operatorId, String idempotencyKey) {
        VerificationMapper.VerificationEventRow row = mapper.findEvent(operatorId, idempotencyKey);
        return row == null ? Optional.empty()
                : Optional.of(new VerificationEvent(row.eventId(), row.tokenId(), row.orderItemId(),
                        row.result(), row.failureCode(), row.requestFingerprint(),
                        row.verifiedAt(), row.liftSlotId()));
    }

    @Override
    public long insertEvent(NewVerificationEvent event) {
        return mapper.insertEvent(event);
    }

    @Override
    public int markToken(long tokenId, String fromStatus, String toStatus) {
        return mapper.markToken(tokenId, fromStatus, toStatus);
    }

    @Override
    public List<IssuableItem> findIssuableItems(long orderId) {
        return mapper.findIssuableItems(orderId);
    }

    @Override
    public boolean hasTokensForItem(long orderItemId) {
        return mapper.countTokensForItem(orderItemId) > 0;
    }

    @Override
    public long insertToken(NewVerificationToken token) {
        return mapper.insertToken(token);
    }

    @Override
    public long usedCount(long itemId) {
        return mapper.usedCount(itemId);
    }

    @Override
    public boolean hasUsedToken(long orderId) {
        return mapper.hasUsedToken(orderId);
    }

    @Override
    public int voidUnusedForOrder(long orderId) {
        return mapper.voidUnusedForOrder(orderId);
    }
}
