package pe.axiz.paymentprocessing.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pe.axiz.paymentprocessing.application.command.AuthorizePaymentCommand;
import pe.axiz.paymentprocessing.domain.model.Money;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;

import java.math.BigDecimal;

public record AuthorizePaymentRequest(
        @NotBlank String merchantId,
        @NotBlank String externalReference,
        String customerId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String currency,
        @NotNull PaymentMethod method,
        String country
) {
    public AuthorizePaymentCommand toCommand() {
        return new AuthorizePaymentCommand(
                merchantId,
                externalReference,
                customerId,
                new Money(amount, currency),
                method,
                country
        );
    }
}
