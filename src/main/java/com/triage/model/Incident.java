package com.triage.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String podName;
    private String namespace;
    private String errorType;

    @Column(columnDefinition = "TEXT")
    private String rawLogs;

    @Column(columnDefinition = "TEXT")
    private String aiSummary;

    @Column(columnDefinition = "TEXT")
    private String aiFix;

    private String severity;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getPodName() { return podName; }
    public void setPodName(String v) { this.podName = v; }
    public String getNamespace() { return namespace; }
    public void setNamespace(String v) { this.namespace = v; }
    public String getErrorType() { return errorType; }
    public void setErrorType(String v) { this.errorType = v; }
    public String getRawLogs() { return rawLogs; }
    public void setRawLogs(String v) { this.rawLogs = v; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String v) { this.aiSummary = v; }
    public String getAiFix() { return aiFix; }
    public void setAiFix(String v) { this.aiFix = v; }
    public String getSeverity() { return severity; }
    public void setSeverity(String v) { this.severity = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
