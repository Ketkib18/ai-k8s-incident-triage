package com.triage.service;

import com.triage.model.Incident;
import com.triage.model.IncidentRepository;
import io.kubernetes.client.openapi.ApiClient;
import io.kubernetes.client.openapi.apis.CoreV1Api;
import io.kubernetes.client.openapi.models.CoreV1Event;
import io.kubernetes.client.openapi.models.CoreV1EventList;
import io.kubernetes.client.util.Config;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class KubeWatcherService {

    private final CoreV1Api api;
    private final ClaudeService claudeService;
    private final SlackService slackService;
    private final IncidentRepository repo;
    private final MeterRegistry meterRegistry;
    private final Set<String> processed = ConcurrentHashMap.newKeySet();

    public KubeWatcherService(ClaudeService claudeService, SlackService slackService,
                               IncidentRepository repo, MeterRegistry meterRegistry) throws Exception {
        ApiClient client = Config.defaultClient();
        this.api = new CoreV1Api(client);
        this.claudeService = claudeService;
        this.slackService = slackService;
        this.repo = repo;
        this.meterRegistry = meterRegistry;
    }

    @Scheduled(fixedRate = 60000)
    public void watchEvents() {
        try {
            CoreV1EventList events = api.listEventForAllNamespaces().execute();
            for (CoreV1Event event : events.getItems()) {
                if (!"Warning".equals(event.getType())) continue;

                String uid = event.getMetadata().getUid();
                if (processed.contains(uid)) continue;
                processed.add(uid);

                String podName = event.getInvolvedObject().getName();
                String namespace = event.getInvolvedObject().getNamespace();
                String reason = event.getReason();

                String logs = fetchLogs(podName, namespace);

                System.out.println("Detected issue: " + podName + " → " + reason);
                meterRegistry.counter("incidents_detected_total", "namespace", namespace).increment();

                Map<String, String> analysis = claudeService.analyze(podName, reason, logs);
                String severity = analysis.get("severity");

                Incident incident = new Incident();
                incident.setPodName(podName);
                incident.setNamespace(namespace);
                incident.setErrorType(reason);
                incident.setRawLogs(logs);
                incident.setAiSummary(analysis.get("summary"));
                incident.setAiFix(analysis.get("fix"));
                incident.setSeverity(severity);
                repo.save(incident);

                meterRegistry.counter("incidents_triaged_total", "severity", severity).increment();

                slackService.sendAlert(podName, namespace, severity,
                    analysis.get("summary"), analysis.get("fix"));

                System.out.println("Triaged: " + podName + " → " + severity);
            }
        } catch (Exception e) {
            System.err.println("Watch error: " + e.getMessage());
            meterRegistry.counter("watch_errors_total").increment();
        }
    }

    private String fetchLogs(String podName, String namespace) {
        try {
            return api.readNamespacedPodLog(podName, namespace)
                .tailLines(50).execute();
        } catch (Exception e) {
            return "Log fetch failed: " + e.getMessage();
        }
    }
}
