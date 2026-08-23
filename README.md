# AI-Powered Kubernetes Incident Triage System

An automated incident detection and triage system that watches Kubernetes clusters for pod failures, uses AI (Ollama/LLaMA) to analyze error logs, generates root cause analysis with fix recommendations, and delivers alerts to Slack — all running inside the cluster it monitors.

## Architecture

    K8s Pod Crashes → Warning Event
                        ↓
               Spring Boot Watcher (polls every 60s)
                        ↓
                Fetches pod logs (last 50 lines)
                        ↓
               Ollama LLM (llama3.2:3b)
               Analyzes logs → returns RCA + fix
                        ↓
            ┌───────────┼───────────┐
       PostgreSQL    Slack Alert    Prometheus
       (store)       (notify)      (metrics)
            ↓                          ↓
        REST API                   Grafana
       /api/incidents            Dashboard

## Features

- **Cluster-wide monitoring** — watches all namespaces, not just one app
- **Real AI triage** — LLM reads actual error logs and provides context-specific root cause analysis
- **Slack alerts** — formatted alerts with severity colors (🔴 Critical, 🟠 High, 🟡 Medium, 🟢 Low)
- **Incident history** — every incident stored in PostgreSQL with timestamp, logs, AI analysis
- **REST API** — query incidents programmatically via /api/incidents
- **Custom metrics** — incident count by severity and namespace exposed to Prometheus
- **Grafana dashboard** — real-time incident table with AI-generated root causes
- **RBAC** — ServiceAccount with least-privilege ClusterRole for K8s API access

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Application | Spring Boot 3.3, Java 17 |
| K8s Client | kubernetes-client-java |
| AI Engine | Ollama (llama3.2:3b) |
| Database | PostgreSQL 16 |
| Alerting | Slack Incoming Webhooks |
| Metrics | Micrometer + Prometheus |
| Dashboards | Grafana |
| Container | Docker |
| Orchestration | Kubernetes (kind) |
| Monitoring | kube-prometheus-stack (Helm) |

## Project Structure

    ├── src/main/java/com/triage/
    │   ├── Application.java              # Entry point, enables scheduling
    │   ├── model/
    │   │   ├── Incident.java             # JPA entity (incidents table)
    │   │   └── IncidentRepository.java   # Spring Data repository
    │   ├── service/
    │   │   ├── ClaudeService.java        # Ollama integration for AI analysis
    │   │   ├── KubeWatcherService.java   # K8s event watcher + orchestrator
    │   │   └── SlackService.java         # Slack webhook alerts
    │   └── controller/
    │       └── IncidentController.java   # REST API endpoints
    ├── src/main/resources/
    │   └── application.yml               # App configuration
    ├── k8s-deploy.yml                    # K8s Deployment + RBAC + Service
    ├── service-fix.yml                   # Service with named port for Prometheus
    ├── servicemonitor.yml                # Prometheus ServiceMonitor
    ├── Dockerfile                        # Container image
    └── pom.xml                           # Maven dependencies

## How It Works

1. **Detection** — Spring Boot polls K8s API every 60s for Warning events across all namespaces
2. **Log collection** — fetches last 50 lines of the failing pod's logs
3. **AI analysis** — sends logs to Ollama with a structured prompt requesting root cause, severity, and fix
4. **Storage** — saves incident record to PostgreSQL (pod, namespace, error, logs, AI summary, severity)
5. **Alerting** — posts formatted alert to Slack with severity indicator
6. **Metrics** — increments Prometheus counters for incidents detected/triaged by namespace and severity

## Sample AI Triage Output

**Input:** Pod fresh-test in default namespace with log: FATAL: connection refused to redis:6379

**AI Response:**

    SUMMARY: Redis service is not running or reachable
    SEVERITY: critical
    FIX: Check and restart the Redis pod

## Quick Start

### Prerequisites

Java 17+, Maven, Docker, kubectl, kind, Helm, Ollama

### Setup

    # 1. Start Ollama
    ollama pull llama3.2:3b

    # 2. Create kind cluster
    kind create cluster --name triage

    # 3. Start PostgreSQL
    docker run -d --name triage-db \
      -e POSTGRES_USER=triage \
      -e POSTGRES_PASSWORD=triage123 \
      -e POSTGRES_DB=incidents_db \
      -p 5432:5432 --restart=always postgres:16

    # 4. Build and deploy
    mvn clean package -DskipTests
    docker build -t incident-watcher:2.0 .
    kind load docker-image incident-watcher:2.0 --name triage
    kubectl create namespace triage
    kubectl apply -f k8s-deploy.yml -n triage

    # 5. Install monitoring
    helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
    helm install monitoring prometheus-community/kube-prometheus-stack \
      --namespace monitoring --create-namespace
    kubectl apply -f servicemonitor.yml

    # 6. Test with a crashing pod
    kubectl run crash-test --image=busybox -- /bin/sh -c "echo 'ERROR: connection refused'; exit 1"

### Access

| Service | Command |
|---------|---------|
| REST API | curl http://localhost:8080/api/incidents |
| Grafana | kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80 |
| Prometheus | kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090:9090 |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/incidents | List all incidents |
| GET | /api/incidents/{id} | Get incident by ID |
| GET | /actuator/prometheus | Prometheus metrics |
| GET | /actuator/health | Health check |

## Screenshots

### Slack Alerts
_AI-generated incident alerts with severity colors posted to #all-devops channel_
<img width="1804" height="886" alt="image" src="https://github.com/user-attachments/assets/88e3677e-4b3a-49b4-9197-589b95dee871" />


### Grafana Dashboard
_Custom dashboard showing incident table with pod names, namespaces, AI root cause analysis, and fix recommendations_
<img width="1804" height="886" alt="image" src="https://github.com/user-attachments/assets/26d4d980-a43a-46e0-908c-4faba2b9dc32" />


### Prometheus Targets
_ServiceMonitor auto-discovery showing incident-watcher as UP target_
<img width="1804" height="886" alt="image" src="https://github.com/user-attachments/assets/93bec7bc-4c33-4900-ad67-055009d15ecd" />

