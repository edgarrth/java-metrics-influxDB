package pe.axiz.paymentprocessing.domain.model;

import java.util.Objects;

public record Merchant(String merchantId, String legalName, String mcc, String country, boolean active) {
    public Merchant {
        Objects.requireNonNull(merchantId, "merchantId is required");
        Objects.requireNonNull(legalName, "legalName is required");
        Objects.requireNonNull(mcc, "mcc is required");
        Objects.requireNonNull(country, "country is required");
        if (merchantId.isBlank()) throw new DomainException("merchantId cannot be blank");
        if (legalName.isBlank()) throw new DomainException("legalName cannot be blank");
        if (!mcc.matches("\\d{4}")) throw new DomainException("mcc must contain four digits");
        country = country.trim().toUpperCase();
        if (!country.matches("[A-Z]{2}")) throw new DomainException("country must be ISO-3166 alpha-2");
    }
}
