package com.triage.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.Map;

@Service
public class SlackService {

    private final RestTemplate rest = new RestTemplate();
    private final String webhookUrl;

    public SlackService(@Value("${slack.webhook-url}") String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public void sendAlert(String podName, String namespace, String severity,
                          String summary, String fix) {
        String emoji = switch (severity.toLowerCase()) {
            case "critical" -> "🔴";
            case "high" -> "🟠";
            case "medium" -> "🟡";
            default -> "🟢";
        };

        String message = String.format(
            "%s *Incident — %s*\n*Pod:* %s (%s)\n*RCA:* %s\n*Fix:* %s",
            emoji, severity.toUpperCase(), podName, namespace, summary, fix);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> req = new HttpEntity<>(Map.of("text", message), headers);
        rest.postForEntity(webhookUrl, req, String.class);
    }
}
