package com.triage.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@Service
public class ClaudeService {

    private final RestTemplate rest = new RestTemplate();
    private final String ollamaUrl;

    public ClaudeService(@Value("${ollama.url:http://localhost:11434}") String ollamaUrl) {
        this.ollamaUrl = ollamaUrl;
    }

    public Map<String, String> analyze(String podName, String errorType, String logs) {
        String prompt = String.format(
            "You are a Kubernetes incident triage expert. Analyze this pod failure:\n" +
            "Pod: %s\nError: %s\nLogs:\n%s\n\n" +
            "Respond in this exact format only, no extra text:\n" +
            "SUMMARY: <one line root cause>\n" +
            "SEVERITY: <critical|high|medium|low>\n" +
            "FIX: <specific fix in one line>", podName, errorType, logs);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
            "model", "llama3.2:3b",
            "messages", List.of(Map.of("role", "user", "content", prompt)),
            "stream", false
        );

        try {
            HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
            Map response = rest.postForObject(ollamaUrl + "/api/chat", req, Map.class);
            Map message = (Map) response.get("message");
            String text = (String) message.get("content");
            System.out.println("Ollama response: " + text);
            return parseResponse(text);
        } catch (Exception e) {
            System.err.println("Ollama error: " + e.getMessage());
            return Map.of("summary", "AI unavailable: " + errorType, "severity", "medium", "fix", "Check manually");
        }
    }

    private Map<String, String> parseResponse(String response) {
        String summary = "", severity = "medium", fix = "";
        boolean inFix = false;
        for (String line : response.split("\n")) {
            if (line.startsWith("SUMMARY:")) { summary = line.substring(8).trim(); inFix = false; }
            else if (line.startsWith("SEVERITY:")) { severity = line.substring(9).trim(); inFix = false; }
            else if (line.startsWith("FIX:")) { fix = line.substring(4).trim(); inFix = true; }
            else if (inFix && !line.isBlank()) fix += " " + line.trim();
        }
        return Map.of("summary", summary, "severity", severity, "fix", fix);
    }
}
