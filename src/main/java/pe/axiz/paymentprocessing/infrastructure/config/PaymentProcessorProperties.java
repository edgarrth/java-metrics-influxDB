package pe.axiz.paymentprocessing.infrastructure.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Validated
@ConfigurationProperties(prefix = "app.payment-processor")
public record PaymentProcessorProperties(
        @NotBlank String acquirerName,
        @DecimalMin("0.01") BigDecimal maxAutoApproveAmount,
        @Min(1) @Max(100) int riskDeclineThreshold
) {
}
