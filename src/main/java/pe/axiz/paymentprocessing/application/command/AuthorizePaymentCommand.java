package pe.axiz.paymentprocessing.application.command;

import pe.axiz.paymentprocessing.domain.model.Money;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;

import java.util.Objects;

public record AuthorizePaymentCommand(
        String merchantId,
        String externalReference,
        String customerId,
        Money money,
        PaymentMethod method,
        String country
) {
    public AuthorizePaymentCommand {
        merchantId = requireText(merchantId, "merchantId");
        externalReference = requireText(externalReference, "externalReference");
        Objects.requireNonNull(money, "money is required");
        Objects.requireNonNull(method, "method is required");
        country = country == null || country.isBlank() ? "PE" : country.trim().toUpperCase();
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value.trim();
    }
}
