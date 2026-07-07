package pe.axiz.paymentprocessing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import pe.axiz.paymentprocessing.infrastructure.config.InfluxDbProperties;
import pe.axiz.paymentprocessing.infrastructure.config.PaymentProcessorProperties;

@SpringBootApplication
@EnableConfigurationProperties({InfluxDbProperties.class, PaymentProcessorProperties.class})
public class PaymentProcessingApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentProcessingApplication.class, args);
    }
}
