package pe.axiz.paymentprocessing.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.influx")
public record InfluxDbProperties(
        @NotBlank String url,
        @NotBlank String token,
        @NotBlank String org,
        @NotBlank String bucket
) {
}
