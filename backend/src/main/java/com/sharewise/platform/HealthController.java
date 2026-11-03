package com.sharewise.platform;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

/**
 * Point de contrôle technique : permet de vérifier que le backend est démarré.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> checkHealth() {
        return Map.of(
            "application", "ShareWise",
            "status", "UP",
            "message", "ShareWise fonctionne correctement !"
        );
    }
}