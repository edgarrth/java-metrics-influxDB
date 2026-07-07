package pe.axiz.paymentprocessing.application.command;

import java.util.Objects;
import java.util.UUID;

public record CapturePaymentCommand(UUID paymentId) {
    public CapturePaymentCommand {
        Objects.requireNonNull(paymentId, "paymentId is required");
    }
}
