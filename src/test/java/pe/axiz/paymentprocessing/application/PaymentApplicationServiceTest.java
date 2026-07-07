package pe.axiz.paymentprocessing.application;

import org.junit.jupiter.api.Test;
import pe.axiz.paymentprocessing.application.command.AuthorizePaymentCommand;
import pe.axiz.paymentprocessing.application.query.PaymentMetricsSummary;
import pe.axiz.paymentprocessing.domain.model.Merchant;
import pe.axiz.paymentprocessing.domain.model.Money;
import pe.axiz.paymentprocessing.domain.model.Payment;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;
import pe.axiz.paymentprocessing.domain.model.PaymentStatus;
import pe.axiz.paymentprocessing.domain.model.ProcessorDecision;
import pe.axiz.paymentprocessing.domain.port.out.MerchantRepository;
import pe.axiz.paymentprocessing.domain.port.out.PaymentMetricsPort;
import pe.axiz.paymentprocessing.domain.port.out.PaymentProcessorPort;
import pe.axiz.paymentprocessing.domain.port.out.PaymentRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentApplicationServiceTest {
    @Test
    void shouldAuthorizeAndRecordMetric() {
        var merchantRepository = new InMemoryMerchantRepository();
        var paymentRepository = new InMemoryPaymentRepository();
        var metrics = new InMemoryMetricsPort();
        var processor = (PaymentProcessorPort) command -> new ProcessorDecision(true, "AXIZ_TEST", "00", "AXZ123456", 10, 120, null);
        var service = new PaymentApplicationService(
                merchantRepository,
                paymentRepository,
                processor,
                metrics,
                Clock.fixed(Instant.parse("2026-07-06T10:00:00Z"), ZoneOffset.UTC)
        );

        var result = service.authorize(new AuthorizePaymentCommand(
                "mrc_axiz_testing",
                "order-001",
                "cus-001",
                new Money(new BigDecimal("99.90"), "PEN"),
                PaymentMethod.CARD,
                "PE"
        ));

        assertEquals(PaymentStatus.AUTHORIZED, result.status());
        assertEquals(1, paymentRepository.payments.size());
        assertEquals(1, metrics.authorizations);
    }

    @Test
    void shouldCaptureAuthorizedPayment() {
        var merchantRepository = new InMemoryMerchantRepository();
        var paymentRepository = new InMemoryPaymentRepository();
        var metrics = new InMemoryMetricsPort();
        var processor = (PaymentProcessorPort) command -> new ProcessorDecision(true, "AXIZ_TEST", "00", "AXZ123456", 10, 120, null);
        var service = new PaymentApplicationService(
                merchantRepository,
                paymentRepository,
                processor,
                metrics,
                Clock.fixed(Instant.parse("2026-07-06T10:00:00Z"), ZoneOffset.UTC)
        );
        var authorized = service.authorize(new AuthorizePaymentCommand(
                "mrc_axiz_testing", "order-002", "cus-001",
                new Money(new BigDecimal("50.00"), "PEN"), PaymentMethod.WALLET, "PE"));

        var captured = service.capture(new pe.axiz.paymentprocessing.application.command.CapturePaymentCommand(authorized.paymentId()));

        assertEquals(PaymentStatus.CAPTURED, captured.status());
        assertTrue(metrics.captures > 0);
    }

    private static class InMemoryMerchantRepository implements MerchantRepository {
        @Override
        public Optional<Merchant> findById(String merchantId) {
            return Optional.of(new Merchant(merchantId, "Axiz Test", "5734", "PE", true));
        }
        @Override
        public List<Merchant> findAllActive() {
            return List.of(new Merchant("mrc_axiz_testing", "Axiz Test", "5734", "PE", true));
        }
    }

    private static class InMemoryPaymentRepository implements PaymentRepository {
        private final List<Payment> payments = new ArrayList<>();
        @Override
        public Payment save(Payment payment) {
            payments.removeIf(p -> p.paymentId().equals(payment.paymentId()));
            payments.add(payment);
            return payment;
        }
        @Override
        public Optional<Payment> findById(UUID paymentId) {
            return payments.stream().filter(payment -> payment.paymentId().equals(paymentId)).findFirst();
        }
        @Override
        public boolean existsByMerchantIdAndExternalReference(String merchantId, String externalReference) {
            return payments.stream().anyMatch(payment -> payment.merchantId().equals(merchantId) && payment.externalReference().equals(externalReference));
        }
    }

    private static class InMemoryMetricsPort implements PaymentMetricsPort {
        private int authorizations;
        private int captures;
        @Override
        public void recordAuthorization(Payment payment, ProcessorDecision decision) { authorizations++; }
        @Override
        public void recordCapture(Payment payment, long latencyMs) { captures++; }
        @Override
        public PaymentMetricsSummary summarize(String merchantId, String window) { return PaymentMetricsSummary.empty(merchantId, window, Instant.now()); }
    }
}
