package pe.axiz.paymentprocessing.application.query;

import pe.axiz.paymentprocessing.domain.model.Payment;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;
import pe.axiz.paymentprocessing.domain.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        String merchantId,
        String externalReference,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod method,
        PaymentStatus status,
        String processor,
        String processorCode,
        String authorizationCode,
        int riskScore,
        String declineReason,
        Instant authorizedAt,
        Instant capturedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.paymentId(),
                payment.merchantId(),
                payment.externalReference(),
                payment.customerId(),
                payment.money().amount(),
                payment.money().currency(),
                payment.method(),
                payment.status(),
                payment.processor(),
                payment.processorCode(),
                payment.authorizationCode(),
                payment.riskScore(),
                payment.declineReason(),
                payment.authorizedAt(),
                payment.capturedAt(),
                payment.createdAt(),
                payment.updatedAt()
        );
    }
}
