package org.helpinghands.matching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@SpringBootApplication
public class MatchingEngineApplication {
    public static void main(String[] args) {
        SpringApplication.run(MatchingEngineApplication.class, args);
    }
}

@RestController
@RequestMapping("/internal/matching")
class MatchingHealthController {
    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "service", "matching-engine");
    }
}
