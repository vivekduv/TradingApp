# TradingApp - Deployment and Configuration Guide

## Quick Start

### Local Development with Docker Compose

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f tradingapp

# Stop services
docker-compose down
```

Access the application:
- **Application**: http://localhost:8080
- **Metrics**: http://localhost:9090/metrics
- **Prometheus**: http://localhost:9091
- **Grafana**: http://localhost:3000 (admin/admin)
- **Kafka**: localhost:9092
- **MongoDB**: localhost:27017

### Local Development with Gradle

```bash
# Build the project
./gradlew build

# Run with development profile
./gradlew bootRun --args='--spring.profiles.active=development'

# Or set environment variables
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export MONGO_URI=mongodb://mongoadmin:secret@localhost:27017/trades?authSource=admin
./gradlew bootRun
```

## Configuration Management

### 1. Application Profiles

The application supports three profiles:

- **development** - Default, optimized for local development
- **staging** - Pre-production environment
- **prod** - Production environment with performance optimizations

### 2. Configuration Sources (Priority Order)

1. **System Properties** (highest priority)
   ```bash
   java -jar app.jar -Dapp.environment=production
   ```

2. **Environment Variables**
   ```bash
   export KAFKA_BOOTSTRAP_SERVERS=kafka:9092
   export MONGO_URI=mongodb://mongo:27017
   ```

3. **Profile-Specific YAML** (`application-{profile}.yml`)
   - `application-prod.yml`
   - `application-staging.yml`
   - `application.yml` (default)

4. **Application Code Defaults** (lowest priority)

### 3. Key Configuration Properties

#### Kafka
```bash
KAFKA_BOOTSTRAP_SERVERS=kafka:9092
KAFKA_INPUT_TOPIC=fix-exec-report
KAFKA_OUTPUT_TOPIC=trade-compressed
KAFKA_BATCH_SIZE=128
KAFKA_LINGER_MS=50
```

#### MongoDB
```bash
MONGO_URI=mongodb://user:pass@host:27017/admin
MONGO_DATABASE=trades
MONGO_TRADE_COLLECTION=trades
```

#### Flink
```bash
FLINK_PARALLELISM=32
```

#### Features
```bash
ENABLE_VALIDATION=true
ENABLE_DEDUPLICATION=true
ENABLE_AGGREGATION=true
ENABLE_METRICS=true
```

## Kubernetes Deployment

### Prerequisites

- Kubernetes cluster (1.20+)
- kubectl configured
- Docker image pushed to registry

### Step 1: Create Secrets

```bash
# Edit with your actual credentials
kubectl create secret generic tradingapp-secrets \
  --from-literal=mongo-uri='mongodb://user:pass@mongodb:27017/admin'

# Or apply from file
kubectl apply -f k8s/tradingapp-secrets.yaml
```

### Step 2: Create ConfigMaps and RBAC

```bash
kubectl apply -f k8s/tradingapp-env-configmap.yaml
```

### Step 3: Create Application ConfigMap

```bash
kubectl apply -f k8s/tradingapp-configmap.yaml
```

### Step 4: Deploy Application

```bash
kubectl apply -f k8s/tradingapp-deployment.yaml
```

### Step 5: Create Service

```bash
kubectl apply -f k8s/tradingapp-service.yaml
```

### Verify Deployment

```bash
# Check pod status
kubectl get pods -l app=tradingapp
kubectl describe pod <pod-name>

# View logs
kubectl logs -f <pod-name>

# Access metrics
kubectl port-forward svc/tradingapp-metrics 9090:9090
curl http://localhost:9090/metrics
```

## Configuration Updates at Runtime

### Option 1: Update ConfigMap (Kubernetes)

```bash
# Edit the ConfigMap
kubectl edit configmap tradingapp-env

# Rolling restart the deployment
kubectl rollout restart deployment/tradingapp

# Monitor the rollout
kubectl rollout status deployment/tradingapp
```

### Option 2: Direct API Call (Development Only)

The ConfigurationService provides runtime updates:

```bash
# Get current configuration
curl http://localhost:8080/actuator/configprops

# Get environment variables
curl http://localhost:8080/actuator/env
```

### Option 3: Environment Variables

Update environment variables and restart the pod:

```bash
kubectl set env deployment/tradingapp KAFKA_BATCH_SIZE=256 --overwrite
kubectl rollout restart deployment/tradingapp
```

## Monitoring and Observability

### Actuator Endpoints

```bash
# Health check
curl http://localhost:8080/actuator/health

# Readiness probe
curl http://localhost:8080/actuator/health/readiness

# Liveness probe
curl http://localhost:8080/actuator/health/liveness

# Metrics
curl http://localhost:8080/actuator/metrics

# Configuration properties
curl http://localhost:8080/actuator/configprops

# Environment variables
curl http://localhost:8080/actuator/env
```

### Prometheus Metrics

Access metrics at: `http://localhost:9090/metrics`

Key metrics:
- `flink_taskmanager_job_task_operator_watermark`
- `kafka_producer_record_send_latency`
- `mongodb_command_duration`
- `jvm_memory_used_bytes`
- `process_cpu_usage`

### Grafana Dashboards

1. Access Grafana: http://localhost:3000
2. Login: admin/admin
3. Create dashboards using Prometheus as datasource
4. Query metrics for visualization

## Performance Tuning

### For Development
```yaml
app:
  flink:
    parallelism: 4
  mapping:
    cacheSize: 5000
```

### For Staging
```yaml
app:
  flink:
    parallelism: 16
  mapping:
    cacheSize: 50000
```

### For Production
```yaml
app:
  flink:
    parallelism: 32
  mapping:
    cacheSize: 100000
  kafka:
    batchSize: 256
    lingerMs: 50
```

## Troubleshooting

### Application not starting

```bash
# Check logs
kubectl logs <pod-name>

# Check events
kubectl describe pod <pod-name>

# Check resource availability
kubectl top nodes
kubectl top pods
```

### Configuration not being applied

```bash
# Verify ConfigMap
kubectl get configmap tradingapp-env -o yaml

# Check if pod restarted
kubectl rollout history deployment/tradingapp

# Force restart
kubectl rollout restart deployment/tradingapp
```

### Performance issues

1. **Increase parallelism**
   ```bash
   kubectl set env deployment/tradingapp FLINK_PARALLELISM=64 --overwrite
   ```

2. **Increase cache size**
   ```bash
   kubectl set env deployment/tradingapp MAPPING_CACHE_SIZE=200000 --overwrite
   ```

3. **Adjust Kafka batch settings**
   ```bash
   kubectl set env deployment/tradingapp KAFKA_BATCH_SIZE=512 --overwrite
   kubectl set env deployment/tradingapp KAFKA_LINGER_MS=100 --overwrite
   ```

4. **Monitor resource usage**
   ```bash
   kubectl top pods -l app=tradingapp --containers
   ```

## Scaling

### Horizontal Scaling

```bash
# Scale to 4 replicas
kubectl scale deployment tradingapp --replicas=4

# Or edit deployment
kubectl edit deployment tradingapp
# Change replicas: 4
```

### Vertical Scaling (Resources)

Edit deployment and adjust:

```yaml
resources:
  requests:
    cpu: "2"
    memory: "4Gi"
  limits:
    cpu: "8"
    memory: "12Gi"
```

Then apply:
```bash
kubectl apply -f k8s/tradingapp-deployment.yaml
```

## Rolling Updates

```bash
# Update image
kubectl set image deployment/tradingapp \
  tradingapp=tradingapp:v1.1.0 --record

# Check rollout status
kubectl rollout status deployment/tradingapp

# Rollback if needed
kubectl rollout undo deployment/tradingapp
```

## Security Best Practices

1. **Use Kubernetes Secrets** for sensitive data
   ```bash
   kubectl create secret generic tradingapp-secrets \
     --from-literal=mongo-uri='...' \
     --from-literal=kafka-password='...'
   ```

2. **Enable Pod Security Policy**
   ```yaml
   securityContext:
     runAsNonRoot: true
     runAsUser: 1000
     allowPrivilegeEscalation: false
   ```

3. **Use Network Policies** for network segmentation
   ```bash
   kubectl apply -f k8s/network-policy.yaml
   ```

4. **Rotate credentials regularly**
   ```bash
   kubectl create secret generic tradingapp-secrets \
     --from-literal=mongo-uri='...' --dry-run=client -o yaml | \
     kubectl apply -f -
   ```

## Backup and Disaster Recovery

### MongoDB Backup

```bash
# Manual backup
kubectl exec -it <mongo-pod> -- mongodump --uri="mongodb://..." \
  --out=/backup

# Restore
kubectl exec -it <mongo-pod> -- mongorestore --uri="..." /backup
```

### Configuration Backup

```bash
# Backup all K8s resources
kubectl get all,cm,secret -o yaml > backup-$(date +%s).yaml

# Restore
kubectl apply -f backup-*.yaml
```

## Useful Commands

```bash
# Port forwarding for local access
kubectl port-forward svc/tradingapp 8080:8080
kubectl port-forward svc/tradingapp-metrics 9090:9090

# Stream logs
kubectl logs -f deployment/tradingapp

# Get pod shell
kubectl exec -it <pod-name> -- /bin/bash

# Check events
kubectl get events --sort-by='.lastTimestamp'

# Describe resources
kubectl describe deployment tradingapp
kubectl describe service tradingapp

# Get resource YAML
kubectl get deployment tradingapp -o yaml

# Watch pod status
kubectl get pods -w -l app=tradingapp
```

## Support and Documentation

- [CONFIG_GUIDE.md](./CONFIG_GUIDE.md) - Detailed configuration reference
- [Spring Boot Docs](https://spring.io/projects/spring-boot)
- [Kubernetes Docs](https://kubernetes.io/docs/)
- [Flink Docs](https://flink.apache.org/docs/stable/)
- [Kafka Docs](https://kafka.apache.org/documentation/)

