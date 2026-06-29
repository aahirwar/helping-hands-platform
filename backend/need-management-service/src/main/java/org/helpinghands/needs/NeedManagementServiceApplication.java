package org.helpinghands.needs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@SpringBootApplication
public class NeedManagementServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NeedManagementServiceApplication.class, args);
    }
}

@RestController
@RequestMapping("/internal/needs")
class NeedHealthController {
    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "need-management-service");
    }
}
