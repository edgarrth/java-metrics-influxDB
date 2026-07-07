package pe.axiz.paymentprocessing.infrastructure.inbound.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.axiz.paymentprocessing.application.PaymentApplicationService;
import pe.axiz.paymentprocessing.application.query.PaymentMetricsSummary;

@RestController
@RequestMapping("/v1/payments/metrics")
public class PaymentMetricsController {
    private final PaymentApplicationService service;

    public PaymentMetricsController(PaymentApplicationService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public PaymentMetricsSummary summary(
            @RequestParam String merchantId,
            @RequestParam(defaultValue = "1h") String window
    ) {
        return service.metricsSummary(merchantId, window);
    }
}
