package edu.sysu.snowfield.verification.application;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.order.application.OrderFulfillmentService;
import edu.sysu.snowfield.verification.domain.VerificationCodeGenerator;

/** 核销用例：签发、作废与核销事务均在此编排，Controller 不持有事务边界。 */
@Service
public class VerificationApplicationService implements VerificationIssuePort {

    static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;

    private final VerificationWritePort writePort;

    private final OrderFulfillmentService orders;

    public VerificationApplicationService(VerificationWritePort writePort, OrderFulfillmentService orders) {
        this.orders = orders;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public List<IssuedCode> issueForOrder(long orderId) {
        List<VerificationIssuePort.IssuedCode> issued = new ArrayList<>();
        for (VerificationWritePort.IssuableItem item : writePort.findIssuableItems(orderId)) {
            if (writePort.hasTokensForItem(item.orderItemId())) {
                continue;
            }
            for (int i = 0; i < item.quantity(); i++) {
                String plain = VerificationCodeGenerator.generatePlainCode();
                String hash = VerificationCodeGenerator.sha256Hex(plain);
                long tokenId = writePort.insertToken(new VerificationWritePort.NewVerificationToken(
                        item.orderItemId(), hash, item.validFrom(), item.validUntil()));
                issued.add(new VerificationIssuePort.IssuedCode(
                        tokenId, item.orderItemId(), plain, item.validFrom(), item.validUntil()));
            }
        }
        return issued;
    }

    @Override
    public boolean hasUsedToken(long orderId) {
        return writePort.hasUsedToken(orderId);
    }

    @Override
    @Transactional
    public void voidForOrder(long orderId) {
        writePort.voidUnusedForOrder(orderId);
    }

    /**
     * 核销。校验失败写 REJECTED 事件并以结果返回（不抛异常），使事件随事务提交；
     * 只有无法关联令牌或幂等/状态冲突才抛异常（无需写事件）。
     */
    @Transactional
    public VerificationResult verify(VerificationCommand command) {
        validate(command);
        String fingerprint = VerificationCodeGenerator.sha256Hex(command.fingerprintBase());
        String tokenHash = VerificationCodeGenerator.sha256Hex(command.tokenCode());

        var previous = writePort.findEvent(command.operatorId(), command.idempotencyKey());
        if (previous.isPresent()) {
            VerificationWritePort.VerificationEvent event = previous.get();
            if (!event.requestFingerprint().equals(fingerprint)) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT,
                        "相同核销幂等键对应了不同请求");
            }
            if ("ACCEPTED".equals(event.result())) {
                return VerificationResult.accepted(event.eventId(), event.tokenId(), event.orderItemId(),
                        event.verifiedAt(), event.liftSlotId(), command.operatorId(), true);
            }
            return VerificationResult.rejected(event.eventId(), event.tokenId(), event.orderItemId(),
                    event.failureCode(), true, command.operatorId());
        }

        VerificationWritePort.VerificationToken token = writePort
                .findTokenByHashForUpdate(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_CODE_NOT_FOUND));

        String failure;
        if ("VOID".equals(token.status())) {
            failure = ErrorCode.VERIFICATION_CODE_VOID.name();
        } else if (!"UNUSED".equals(token.status())) {
            throw new BusinessException(ErrorCode.ALREADY_VERIFIED);
        } else {
            OffsetDateTime now = OffsetDateTime.now();
            if (now.isBefore(token.validFrom()) || !now.isBefore(token.validUntil())) {
                failure = ErrorCode.VERIFICATION_CODE_EXPIRED.name();
            } else if (command.liftSlotId() != null && !command.liftSlotId().equals(token.liftSlotId())) {
                failure = ErrorCode.VERIFICATION_SLOT_MISMATCH.name();
            } else {
                failure = null;
            }
        }

        if (failure != null) {
            long eventId = writePort.insertEvent(new VerificationWritePort.NewVerificationEvent(
                    token.tokenId(), command.liftSlotId(), "REJECTED",
                    command.operatorId(), command.idempotencyKey(), fingerprint, failure));
            return VerificationResult.rejected(eventId, token.tokenId(), token.orderItemId(),
                    failure, false, command.operatorId());
        }

        int changed = writePort.markToken(token.tokenId(), "UNUSED", "USED");
        if (changed != 1) {
            throw new BusinessException(ErrorCode.ALREADY_VERIFIED);
        }
        orders.admit(token.orderItemId(), writePort.usedCount(token.orderItemId()), command.operatorId());
        OffsetDateTime verifiedAt = OffsetDateTime.now();
        long eventId = writePort.insertEvent(new VerificationWritePort.NewVerificationEvent(
                token.tokenId(), command.liftSlotId(), "ACCEPTED",
                command.operatorId(), command.idempotencyKey(), fingerprint, null));
        return VerificationResult.accepted(eventId, token.tokenId(), token.orderItemId(),
                verifiedAt, command.liftSlotId(), command.operatorId(), false);
    }

    private static void validate(VerificationCommand command) {
        if (command == null || command.tokenCode() == null || command.tokenCode().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "tokenCode 不能为空");
        }
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "Idempotency-Key 不能为空");
        }
        if (command.idempotencyKey().codePointCount(0, command.idempotencyKey().length())
                > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "Idempotency-Key 不能超过" + MAX_IDEMPOTENCY_KEY_LENGTH + "个字符");
        }
        if (command.tokenCode().length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "tokenCode 过长");
        }
    }
}
