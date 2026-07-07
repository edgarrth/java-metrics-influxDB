package pe.axiz.paymentprocessing.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentTest {
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-07-06T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void shouldAuthorizeApprovedPaymentAndCaptureIt() {
        var decision = new ProcessorDecision(true, "AXIZ_SIMULATED_ACQUIRER", "00", "AXZ000001", 25, 100, null);
        var payment = Payment.authorize("mrc_axiz_testing", "order-1", "cus-1", new Money(new BigDecimal("100.00"), "PEN"), PaymentMethod.CARD, decision, FIXED_CLOCK);

        assertEquals(PaymentStatus.AUTHORIZED, payment.status());
        payment.capture(FIXED_CLOCK);
        assertEquals(PaymentStatus.CAPTURED, payment.status());
    }

    @Test
    void shouldNotCaptureDeclinedPayment() {
        var decision = new ProcessorDecision(false, "AXIZ_SIMULATED_ACQUIRER", "RISK_DECLINED", null, 90, 100, "Risk score exceeded threshold");
        var payment = Payment.authorize("mrc_axiz_testing", "order-2", "cus-1", new Money(new BigDecimal("100.00"), "PEN"), PaymentMethod.CARD, decision, FIXED_CLOCK);

        assertThrows(DomainException.class, () -> payment.capture(FIXED_CLOCK));
    }
}
