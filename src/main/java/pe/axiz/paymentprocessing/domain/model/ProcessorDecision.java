package pe.axiz.paymentprocessing.domain.model;

import java.util.Objects;

public record ProcessorDecision(
        boolean approved,
        String processor,
        String processorCode,
        String authorizationCode,
        int riskScore,
        long latencyMs,
        String declineReason
) {
    public ProcessorDecision {
        Objects.requireNonNull(processor, "processor is required");
        Objects.requireNonNull(processorCode, "processorCode is required");
        if (riskScore < 0 || riskScore > 100) {
            throw new DomainException("riskScore must be between 0 and 100");
        }
        if (latencyMs < 0) {
            throw new DomainException("latencyMs cannot be negative");
        }
        if (approved && (authorizationCode == null || authorizationCode.isBlank())) {
            throw new DomainException("authorizationCode is required for approved payments");
        }
        if (!approved && (declineReason == null || declineReason.isBlank())) {
            throw new DomainException("declineReason is required for declined payments");
        }
    }
}
