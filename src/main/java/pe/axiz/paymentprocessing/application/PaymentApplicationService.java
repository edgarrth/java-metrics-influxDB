package pe.axiz.paymentprocessing.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.axiz.paymentprocessing.application.command.AuthorizePaymentCommand;
import pe.axiz.paymentprocessing.application.command.CapturePaymentCommand;
import pe.axiz.paymentprocessing.application.query.PaymentMetricsSummary;
import pe.axiz.paymentprocessing.application.query.PaymentResponse;
import pe.axiz.paymentprocessing.domain.model.DomainException;
import pe.axiz.paymentprocessing.domain.model.Payment;
import pe.axiz.paymentprocessing.domain.port.out.MerchantRepository;
import pe.axiz.paymentprocessing.domain.port.out.PaymentMetricsPort;
import pe.axiz.paymentprocessing.domain.port.out.PaymentProcessorPort;
import pe.axiz.paymentprocessing.domain.port.out.PaymentRepository;

import java.time.Clock;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class PaymentApplicationService {
    private final MerchantRepository merchantRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentProcessorPort paymentProcessorPort;
    private final PaymentMetricsPort paymentMetricsPort;
    private final Clock clock;

    public PaymentApplicationService(
            MerchantRepository merchantRepository,
            PaymentRepository paymentRepository,
            PaymentProcessorPort paymentProcessorPort,
            PaymentMetricsPort paymentMetricsPort,
            Clock clock
    ) {
        this.merchantRepository = merchantRepository;
        this.paymentRepository = paymentRepository;
        this.paymentProcessorPort = paymentProcessorPort;
        this.paymentMetricsPort = paymentMetricsPort;
        this.clock = clock;
    }

    @Transactional
    public PaymentResponse authorize(AuthorizePaymentCommand command) {
        var merchant = merchantRepository.findById(command.merchantId())
                .orElseThrow(() -> new NoSuchElementException("Merchant not found: " + command.merchantId()));
        if (!merchant.active()) {
            throw new DomainException("Merchant is inactive");
        }
        if (paymentRepository.existsByMerchantIdAndExternalReference(command.merchantId(), command.externalReference())) {
            throw new DomainException("Duplicated payment externalReference for merchant");
        }

        var decision = paymentProcessorPort.authorize(command);
        var payment = Payment.authorize(
                command.merchantId(),
                command.externalReference(),
                command.customerId(),
                command.money(),
                command.method(),
                decision,
                clock
        );

        var saved = paymentRepository.save(payment);
        paymentMetricsPort.recordAuthorization(saved, decision);
        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse capture(CapturePaymentCommand command) {
        var payment = paymentRepository.findById(command.paymentId())
                .orElseThrow(() -> new NoSuchElementException("Payment not found: " + command.paymentId()));

        var started = System.nanoTime();
        payment.capture(clock);
        var saved = paymentRepository.save(payment);
        var elapsedMs = Math.max(1, (System.nanoTime() - started) / 1_000_000);
        paymentMetricsPort.recordCapture(saved, elapsedMs);
        return PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new NoSuchElementException("Payment not found: " + paymentId));
    }

    @Transactional(readOnly = true)
    public List<?> listMerchants() {
        return merchantRepository.findAllActive();
    }

    public PaymentMetricsSummary metricsSummary(String merchantId, String window) {
        return paymentMetricsPort.summarize(merchantId, window);
    }
}
