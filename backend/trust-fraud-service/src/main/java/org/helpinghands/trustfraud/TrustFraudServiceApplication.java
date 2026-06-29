package org.helpinghands.trustfraud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@SpringBootApplication
public class TrustFraudServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(TrustFraudServiceApplication.class, args);
    }
}

@RestController
@RequestMapping("/internal/trust-fraud")
class TrustFraudHealthController {
    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "trust-fraud-service");
    }
}
