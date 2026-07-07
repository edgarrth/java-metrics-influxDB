package pe.axiz.paymentprocessing.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {
    @Test
    void shouldNormalizeCurrencyAndScale() {
        var money = new Money(new BigDecimal("10.555"), "pen");

        assertEquals(new BigDecimal("10.56"), money.amount());
        assertEquals("PEN", money.currency());
    }

    @Test
    void shouldRejectNegativeAmount() {
        assertThrows(DomainException.class, () -> new Money(new BigDecimal("-1"), "PEN"));
    }
}
