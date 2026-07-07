package pe.axiz.paymentprocessing.infrastructure.outbound.processor;

import org.springframework.stereotype.Component;
import pe.axiz.paymentprocessing.application.command.AuthorizePaymentCommand;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;
import pe.axiz.paymentprocessing.domain.model.ProcessorDecision;
import pe.axiz.paymentprocessing.domain.port.out.PaymentProcessorPort;
import pe.axiz.paymentprocessing.infrastructure.config.PaymentProcessorProperties;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class SimulatedPaymentProcessorAdapter implements PaymentProcessorPort {
    private final PaymentProcessorProperties properties;

    public SimulatedPaymentProcessorAdapter(PaymentProcessorProperties properties) {
        this.properties = properties;
    }

    @Override
    public ProcessorDecision authorize(AuthorizePaymentCommand command) {
        var riskScore = calculateRiskScore(command);
        var exceedsLimit = command.money().amount().compareTo(properties.maxAutoApproveAmount()) > 0;
        var approved = !exceedsLimit && riskScore < properties.riskDeclineThreshold();
        var latencyMs = 80L + Math.abs(Objects.hash(command.externalReference(), command.merchantId())) % 420;

        if (approved) {
            return new ProcessorDecision(
                    true,
                    properties.acquirerName(),
                    "00",
                    buildAuthorizationCode(command),
                    riskScore,
                    latencyMs,
                    null
            );
        }

        var code = exceedsLimit ? "LIMIT_EXCEEDED" : "RISK_DECLINED";
        var reason = exceedsLimit ? "Amount exceeds simulated processor limit" : "Risk score exceeded threshold";
        return new ProcessorDecision(
                false,
                properties.acquirerName(),
                code,
                null,
                riskScore,
                latencyMs,
                reason
        );
    }

    private int calculateRiskScore(AuthorizePaymentCommand command) {
        var base = Math.abs(Objects.hash(command.merchantId(), command.externalReference(), command.customerId())) % 70;
        var amountFactor = command.money().amount().compareTo(new BigDecimal("1000.00")) > 0 ? 15 : 0;
        var methodFactor = command.method() == PaymentMethod.CARD ? 8 : command.method() == PaymentMethod.WALLET ? 4 : 2;
        var crossBorderFactor = "PE".equals(command.country()) ? 0 : 10;
        return Math.min(100, base + amountFactor + methodFactor + crossBorderFactor);
    }

    private String buildAuthorizationCode(AuthorizePaymentCommand command) {
        var hash = Math.abs(Objects.hash(command.merchantId(), command.externalReference(), command.money().amount()));
        return "AXZ" + String.format("%06d", hash % 1_000_000);
    }
}
