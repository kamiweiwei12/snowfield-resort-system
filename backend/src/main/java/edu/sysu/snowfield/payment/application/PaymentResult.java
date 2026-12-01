package edu.sysu.snowfield.payment.application;

import java.time.OffsetDateTime;
import java.util.List;

import edu.sysu.snowfield.verification.application.VerificationIssuePort.IssuedCode;

/** 模拟支付结果，对应 API_CONTRACT PaymentResponse。 */
public record PaymentResult(
        long paymentId,
        String paymentNo,
        long orderId,
        String status,
        String amount,
        String method,
        OffsetDateTime paidAt,
        boolean replayed,
        List<IssuedCode> verificationCodes) {
}
