package pe.axiz.paymentprocessing.domain.model;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Payment {
    private final UUID paymentId;
    private final String merchantId;
    private final String externalReference;
    private final String customerId;
    private final Money money;
    private final PaymentMethod method;
    private PaymentStatus status;
    private final String processor;
    private final String processorCode;
    private final String authorizationCode;
    private final int riskScore;
    private final String declineReason;
    private final Instant authorizedAt;
    private Instant capturedAt;
    private final Instant createdAt;
    private Instant updatedAt;

    private Payment(
            UUID paymentId,
            String merchantId,
            String externalReference,
            String customerId,
            Money money,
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
        this.paymentId = Objects.requireNonNull(paymentId, "paymentId is required");
        this.merchantId = requireText(merchantId, "merchantId");
        this.externalReference = requireText(externalReference, "externalReference");
        this.customerId = customerId;
        this.money = Objects.requireNonNull(money, "money is required");
        this.method = Objects.requireNonNull(method, "method is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.processor = requireText(processor, "processor");
        this.processorCode = requireText(processorCode, "processorCode");
        this.authorizationCode = authorizationCode;
        this.riskScore = riskScore;
        this.declineReason = declineReason;
        this.authorizedAt = authorizedAt;
        this.capturedAt = capturedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        validateState();
    }

    public static Payment authorize(
            String merchantId,
            String externalReference,
            String customerId,
            Money money,
            PaymentMethod method,
            ProcessorDecision decision,
            Clock clock
    ) {
        var now = Instant.now(clock);
        var status = decision.approved() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
        return new Payment(
                UUID.randomUUID(),
                merchantId,
                externalReference,
                customerId,
                money,
                method,
                status,
                decision.processor(),
                decision.processorCode(),
                decision.authorizationCode(),
                decision.riskScore(),
                decision.declineReason(),
                decision.approved() ? now : null,
                null,
                now,
                now
        );
    }

    public static Payment rehydrate(
            UUID paymentId,
            String merchantId,
            String externalReference,
            String customerId,
            Money money,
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
        return new Payment(paymentId, merchantId, externalReference, customerId, money, method, status, processor,
                processorCode, authorizationCode, riskScore, declineReason, authorizedAt, capturedAt, createdAt, updatedAt);
    }

    public void capture(Clock clock) {
        if (status == PaymentStatus.CAPTURED) {
            throw new DomainException("Payment is already captured");
        }
        if (status != PaymentStatus.AUTHORIZED) {
            throw new DomainException("Only authorized payments can be captured");
        }
        this.status = PaymentStatus.CAPTURED;
        this.capturedAt = Instant.now(clock);
        this.updatedAt = this.capturedAt;
    }

    private void validateState() {
        if (riskScore < 0 || riskScore > 100) {
            throw new DomainException("riskScore must be between 0 and 100");
        }
        if (status == PaymentStatus.AUTHORIZED && authorizedAt == null) {
            throw new DomainException("authorizedAt is required for authorized payments");
        }
        if (status == PaymentStatus.CAPTURED && (authorizedAt == null || capturedAt == null)) {
            throw new DomainException("authorizedAt and capturedAt are required for captured payments");
        }
        if (status == PaymentStatus.DECLINED && (declineReason == null || declineReason.isBlank())) {
            throw new DomainException("declineReason is required for declined payments");
        }
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new DomainException(name + " is required");
        }
        return value.trim();
    }

    public UUID paymentId() { return paymentId; }
    public String merchantId() { return merchantId; }
    public String externalReference() { return externalReference; }
    public String customerId() { return customerId; }
    public Money money() { return money; }
    public PaymentMethod method() { return method; }
    public PaymentStatus status() { return status; }
    public String processor() { return processor; }
    public String processorCode() { return processorCode; }
    public String authorizationCode() { return authorizationCode; }
    public int riskScore() { return riskScore; }
    public String declineReason() { return declineReason; }
    public Instant authorizedAt() { return authorizedAt; }
    public Instant capturedAt() { return capturedAt; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
