package pe.axiz.paymentprocessing.infrastructure.inbound.rest;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.axiz.paymentprocessing.domain.model.DomainException;

import java.net.URI;
import java.time.Instant;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        var problem = base(HttpStatus.BAD_REQUEST, "Invalid request", request);
        var details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        problem.setProperty("errors", details);
        return problem;
    }

    @ExceptionHandler({DomainException.class, IllegalArgumentException.class})
    ProblemDetail handleDomain(RuntimeException exception, HttpServletRequest request) {
        var problem = base(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage(), request);
        problem.setTitle("Business rule violation");
        return problem;
    }

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail handleNotFound(NoSuchElementException exception, HttpServletRequest request) {
        return base(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ProblemDetail handleDuplicated(DuplicateKeyException exception, HttpServletRequest request) {
        return base(HttpStatus.CONFLICT, "Duplicated payment externalReference for merchant", request);
    }

    private ProblemDetail base(HttpStatus status, String detail, HttpServletRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://axiz.pe/problems/payment-processing"));
        problem.setProperty("path", request.getRequestURI());
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }
}
