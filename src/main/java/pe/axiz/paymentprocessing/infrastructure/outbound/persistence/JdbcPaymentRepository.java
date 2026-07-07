package pe.axiz.paymentprocessing.infrastructure.outbound.persistence;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.axiz.paymentprocessing.domain.model.Money;
import pe.axiz.paymentprocessing.domain.model.Payment;
import pe.axiz.paymentprocessing.domain.model.PaymentMethod;
import pe.axiz.paymentprocessing.domain.model.PaymentStatus;
import pe.axiz.paymentprocessing.domain.port.out.PaymentRepository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcPaymentRepository implements PaymentRepository {
    private final JdbcClient jdbcClient;

    public JdbcPaymentRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Payment save(Payment payment) {
        jdbcClient.sql("""
                        INSERT INTO payments (
                            payment_id, merchant_id, external_reference, customer_id, amount, currency,
                            payment_method, status, processor, processor_code, authorization_code,
                            risk_score, decline_reason, authorized_at, captured_at, created_at, updated_at
                        ) VALUES (
                            :paymentId, :merchantId, :externalReference, :customerId, :amount, :currency,
                            :paymentMethod, :status, :processor, :processorCode, :authorizationCode,
                            :riskScore, :declineReason, :authorizedAt, :capturedAt, :createdAt, :updatedAt
                        )
                        ON CONFLICT (payment_id) DO UPDATE SET
                            status = EXCLUDED.status,
                            captured_at = EXCLUDED.captured_at,
                            updated_at = EXCLUDED.updated_at
                        """)
                .param("paymentId", payment.paymentId())
                .param("merchantId", payment.merchantId())
                .param("externalReference", payment.externalReference())
                .param("customerId", payment.customerId())
                .param("amount", payment.money().amount())
                .param("currency", payment.money().currency())
                .param("paymentMethod", payment.method().name())
                .param("status", payment.status().name())
                .param("processor", payment.processor())
                .param("processorCode", payment.processorCode())
                .param("authorizationCode", payment.authorizationCode())
                .param("riskScore", payment.riskScore())
                .param("declineReason", payment.declineReason())
                .param("authorizedAt", timestamp(payment.authorizedAt()))
                .param("capturedAt", timestamp(payment.capturedAt()))
                .param("createdAt", Timestamp.from(payment.createdAt()))
                .param("updatedAt", Timestamp.from(payment.updatedAt()))
                .update();
        return payment;
    }

    @Override
    public Optional<Payment> findById(UUID paymentId) {
        return jdbcClient.sql("""
                        SELECT payment_id, merchant_id, external_reference, customer_id, amount, currency,
                               payment_method, status, processor, processor_code, authorization_code,
                               risk_score, decline_reason, authorized_at, captured_at, created_at, updated_at
                        FROM payments
                        WHERE payment_id = :paymentId
                        """)
                .param("paymentId", paymentId)
                .query(paymentRowMapper())
                .optional();
    }

    @Override
    public boolean existsByMerchantIdAndExternalReference(String merchantId, String externalReference) {
        var count = jdbcClient.sql("""
                        SELECT COUNT(1)
                        FROM payments
                        WHERE merchant_id = :merchantId AND external_reference = :externalReference
                        """)
                .param("merchantId", merchantId)
                .param("externalReference", externalReference)
                .query(Long.class)
                .single();
        return count > 0;
    }

    private RowMapper<Payment> paymentRowMapper() {
        return (rs, rowNum) -> Payment.rehydrate(
                rs.getObject("payment_id", UUID.class),
                rs.getString("merchant_id"),
                rs.getString("external_reference"),
                rs.getString("customer_id"),
                new Money(rs.getBigDecimal("amount"), rs.getString("currency")),
                PaymentMethod.valueOf(rs.getString("payment_method")),
                PaymentStatus.valueOf(rs.getString("status")),
                rs.getString("processor"),
                rs.getString("processor_code"),
                rs.getString("authorization_code"),
                rs.getInt("risk_score"),
                rs.getString("decline_reason"),
                instant(rs.getTimestamp("authorized_at")),
                instant(rs.getTimestamp("captured_at")),
                instant(rs.getTimestamp("created_at")),
                instant(rs.getTimestamp("updated_at"))
        );
    }

    private static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }
}
