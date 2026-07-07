package pe.axiz.paymentprocessing.infrastructure.inbound.rest;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.axiz.paymentprocessing.application.PaymentApplicationService;
import pe.axiz.paymentprocessing.application.command.CapturePaymentCommand;
import pe.axiz.paymentprocessing.application.query.PaymentResponse;
import pe.axiz.paymentprocessing.infrastructure.inbound.rest.dto.AuthorizePaymentRequest;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1")
public class PaymentController {
    private final PaymentApplicationService service;

    public PaymentController(PaymentApplicationService service) {
        this.service = service;
    }

    @GetMapping("/merchants")
    public List<?> listMerchants() {
        return service.listMerchants();
    }

    @PostMapping("/payments/authorizations")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse authorize(@Valid @RequestBody AuthorizePaymentRequest request) {
        return service.authorize(request.toCommand());
    }

    @GetMapping("/payments/{paymentId}")
    public PaymentResponse get(@PathVariable UUID paymentId) {
        return service.get(paymentId);
    }

    @PostMapping("/payments/{paymentId}/capture")
    public PaymentResponse capture(@PathVariable UUID paymentId) {
        return service.capture(new CapturePaymentCommand(paymentId));
    }
}
