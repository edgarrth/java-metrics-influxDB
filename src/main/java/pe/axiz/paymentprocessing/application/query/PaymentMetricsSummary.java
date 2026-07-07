package pe.axiz.paymentprocessing.application.query;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentMetricsSummary(
        String merchantId,
        String window,
        long totalAuthorizations,
        long approvedAuthorizations,
        long declinedAuthorizations,
        long capturedPayments,
        BigDecimal authorizedAmount,
        double averageLatencyMs,
        Instant generatedAt
) {
    public static PaymentMetricsSummary empty(String merchantId, String window, Instant generatedAt) {
        return new PaymentMetricsSummary(merchantId, window, 0, 0, 0, 0, BigDecimal.ZERO, 0.0, generatedAt);
    }
}
