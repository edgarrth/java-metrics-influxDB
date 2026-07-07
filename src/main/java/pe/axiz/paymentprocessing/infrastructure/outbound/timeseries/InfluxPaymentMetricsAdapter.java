package pe.axiz.paymentprocessing.infrastructure.outbound.timeseries;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import org.springframework.stereotype.Component;
import pe.axiz.paymentprocessing.application.query.PaymentMetricsSummary;
import pe.axiz.paymentprocessing.domain.model.Payment;
import pe.axiz.paymentprocessing.domain.model.PaymentStatus;
import pe.axiz.paymentprocessing.domain.model.ProcessorDecision;
import pe.axiz.paymentprocessing.domain.port.out.PaymentMetricsPort;
import pe.axiz.paymentprocessing.infrastructure.config.InfluxDbProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class InfluxPaymentMetricsAdapter implements PaymentMetricsPort {
    private static final String MEASUREMENT = "payment_processing_event";
    private static final Set<String> ALLOWED_WINDOWS = Set.of("5m", "15m", "30m", "1h", "6h", "12h", "24h", "7d");

    private final InfluxDBClient influxDBClient;
    private final InfluxDbProperties properties;

    public InfluxPaymentMetricsAdapter(InfluxDBClient influxDBClient, InfluxDbProperties properties) {
        this.influxDBClient = influxDBClient;
        this.properties = properties;
    }

    @Override
    public void recordAuthorization(Payment payment, ProcessorDecision decision) {
        var point = Point.measurement(MEASUREMENT)
                .addTag("event_type", "AUTHORIZATION")
                .addTag("merchant_id", payment.merchantId())
                .addTag("payment_method", payment.method().name())
                .addTag("currency", payment.money().currency())
                .addTag("status", payment.status().name())
                .addTag("processor", payment.processor())
                .addField("amount", payment.money().amount())
                .addField("risk_score", payment.riskScore())
                .addField("latency_ms", decision.latencyMs())
                .time(payment.createdAt(), WritePrecision.MS);
        influxDBClient.getWriteApiBlocking().writePoint(point);
    }

    @Override
    public void recordCapture(Payment payment, long latencyMs) {
        var point = Point.measurement(MEASUREMENT)
                .addTag("event_type", "CAPTURE")
                .addTag("merchant_id", payment.merchantId())
                .addTag("payment_method", payment.method().name())
                .addTag("currency", payment.money().currency())
                .addTag("status", payment.status().name())
                .addTag("processor", payment.processor())
                .addField("amount", payment.money().amount())
                .addField("latency_ms", latencyMs)
                .time(payment.updatedAt(), WritePrecision.MS);
        influxDBClient.getWriteApiBlocking().writePoint(point);
    }

    @Override
    public PaymentMetricsSummary summarize(String merchantId, String window) {
        var safeWindow = normalizeWindow(window);
        var flux = """
                from(bucket: \"%s\")
                  |> range(start: -%s)
                  |> filter(fn: (r) => r._measurement == \"%s\")
                  |> filter(fn: (r) => r.merchant_id == \"%s\")
                """.formatted(properties.bucket(), safeWindow, MEASUREMENT, escapeFlux(merchantId));

        var tables = influxDBClient.getQueryApi().query(flux);
        long totalAuthorizations = 0;
        long approvedAuthorizations = 0;
        long declinedAuthorizations = 0;
        long capturedPayments = 0;
        BigDecimal authorizedAmount = BigDecimal.ZERO;
        long latencyCount = 0;
        double latencyTotal = 0;

        for (var table : tables) {
            for (var record : table.getRecords()) {
                var field = String.valueOf(record.getField());
                var eventType = stringValue(record.getValueByKey("event_type"));
                var status = stringValue(record.getValueByKey("status"));

                if ("latency_ms".equals(field) && record.getValue() instanceof Number value) {
                    latencyTotal += value.doubleValue();
                    latencyCount++;
                }

                if (!"amount".equals(field)) {
                    continue;
                }

                if ("AUTHORIZATION".equals(eventType)) {
                    totalAuthorizations++;
                    if (PaymentStatus.AUTHORIZED.name().equals(status)) {
                        approvedAuthorizations++;
                        authorizedAmount = authorizedAmount.add(toBigDecimal(record.getValue()));
                    } else if (PaymentStatus.DECLINED.name().equals(status)) {
                        declinedAuthorizations++;
                    }
                } else if ("CAPTURE".equals(eventType)) {
                    capturedPayments++;
                }
            }
        }

        var averageLatency = latencyCount == 0 ? 0.0 : latencyTotal / latencyCount;
        return new PaymentMetricsSummary(
                merchantId,
                safeWindow,
                totalAuthorizations,
                approvedAuthorizations,
                declinedAuthorizations,
                capturedPayments,
                authorizedAmount,
                averageLatency,
                Instant.now()
        );
    }

    private String normalizeWindow(String window) {
        var normalized = window == null || window.isBlank() ? "1h" : window.toLowerCase(Locale.ROOT).trim();
        if (!ALLOWED_WINDOWS.contains(normalized)) {
            throw new IllegalArgumentException("Invalid window. Allowed values: " + ALLOWED_WINDOWS);
        }
        return normalized;
    }

    private String escapeFlux(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal bigDecimal) return bigDecimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        return BigDecimal.ZERO;
    }
}
