# Quick Reference - Configuration & Deployment

## 🚀 Quick Start

### Option 1: Local Development with Docker Compose
```bash
cd /Users/vivek/IdeaProjects/TradingApp
docker-compose up -d

# Access application
curl http://localhost:8080/actuator/health

# View logs
docker-compose logs -f tradingapp

# Stop
docker-compose down
```

### Option 2: Local Development with Gradle
```bash
cd /Users/vivek/IdeaProjects/TradingApp

# With environment variables
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export MONGO_URI=mongodb://mongoadmin:secret@localhost:27017/trades?authSource=admin
./gradlew bootRun

# Or with profile
./gradlew bootRun --args='--spring.profiles.active=development'
```

### Option 3: Kubernetes Deployment
```bash
# 1. Create secrets
kubectl apply -f k8s/tradingapp-secrets.yaml

# 2. Create ConfigMaps and RBAC
kubectl apply -f k8s/tradingapp-env-configmap.yaml

# 3. Create application config
kubectl apply -f k8s/tradingapp-configmap.yaml

# 4. Deploy application
kubectl apply -f k8s/tradingapp-deployment.yaml

# 5. Create service
kubectl apply -f k8s/tradingapp-service.yaml

# Verify
kubectl get pods -l app=tradingapp
kubectl logs -f deployment/tradingapp
```

---

## 📝 Essential Configuration Variables

### Kafka (Required)
```bash
KAFKA_BOOTSTRAP_SERVERS=kafka:9092
KAFKA_INPUT_TOPIC=fix-exec-report
KAFKA_OUTPUT_TOPIC=trade-compressed
```

### MongoDB (Required)
```bash
MONGO_URI=mongodb://user:pass@host:27017/admin
MONGO_DATABASE=trades
```

### Performance Tuning (Optional)
```bash
FLINK_PARALLELISM=32           # Higher for production
KAFKA_BATCH_SIZE=128           # Higher for throughput
KAFKA_LINGER_MS=50             # Lower for latency
```

### Feature Flags (Optional)
```bash
ENABLE_VALIDATION=true
ENABLE_DEDUPLICATION=true
ENABLE_AGGREGATION=true
ENABLE_METRICS=true
```

---

## 🔍 Monitoring Endpoints

### Health & Status
```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/health/readiness
curl http://localhost:8080/actuator/health/liveness
```

### Configuration & Environment
```bash
curl http://localhost:8080/actuator/configprops
curl http://localhost:8080/actuator/env
```

### Metrics
```bash
curl http://localhost:8080/actuator/metrics
```

### Service Ports
- **Application**: 8080
- **Metrics**: 9090
- **Prometheus**: 9091 (Docker Compose)
- **Grafana**: 3000 (Docker Compose)

---

## ⚙️ Runtime Configuration Updates (Kubernetes)

### Update Environment Variables
```bash
# Edit ConfigMap
kubectl edit configmap tradingapp-env

# Rolling restart deployment
kubectl rollout restart deployment/tradingapp

# Check rollout status
kubectl rollout status deployment/tradingapp
```

### Scale Application
```bash
# Scale to N replicas
kubectl scale deployment tradingapp --replicas=4

# Or edit directly
kubectl edit deployment tradingapp
# Change replicas: 4
```

### Troubleshoot
```bash
# View logs
kubectl logs -f deployment/tradingapp

# Describe pod
kubectl describe pod <pod-name>

# Get resource YAML
kubectl get deployment tradingapp -o yaml

# Port forward for local access
kubectl port-forward svc/tradingapp 8080:8080
kubectl port-forward svc/tradingapp-metrics 9090:9090
```

---

## 📊 Profiles (Spring Boot)

### Development (Default)
```bash
export SPRING_PROFILES_ACTIVE=development
# Uses application.yml
# Small cache, low parallelism, debug logging
```

### Staging
```bash
export SPRING_PROFILES_ACTIVE=staging
# Uses application-staging.yml
# Medium cache, medium parallelism, info logging
```

### Production
```bash
export SPRING_PROFILES_ACTIVE=prod
# Uses application-prod.yml
# Large cache, high parallelism, warn logging, SSL/TLS
```

---

## 🔐 Kubernetes Secrets Management

### Create/Update Secrets
```bash
# Create from file
kubectl create secret generic tradingapp-secrets \
  --from-literal=mongo-uri='mongodb://...' \
  --from-literal=kafka-password='...'

# Or apply from file
kubectl apply -f k8s/tradingapp-secrets.yaml

# Verify
kubectl get secret tradingapp-secrets
kubectl describe secret tradingapp-secrets
```

### View Secrets (Be Careful!)
```bash
# List secret keys
kubectl get secret tradingapp-secrets -o jsonpath='{.data}'

# View single key (base64 encoded)
kubectl get secret tradingapp-secrets -o jsonpath='{.data.mongo-uri}'
```

---

## 📋 Configuration Files Reference

| File | Purpose |
|------|---------|
| `application.yml` | Default/development configuration |
| `application-prod.yml` | Production configuration |
| `application-staging.yml` | Staging configuration |
| `k8s/tradingapp-configmap.yaml` | K8s application config |
| `k8s/tradingapp-env-configmap.yaml` | K8s environment variables |
| `k8s/tradingapp-secrets.yaml` | K8s secrets (MongoDB, etc.) |
| `docker-compose.yml` | Local dev stack |

---

## 🛠️ Useful Commands

### Build & Run
```bash
# Build
./gradlew build

# Build without tests (faster)
./gradlew build -x test

# Run locally
./gradlew bootRun

# Build Docker image
docker build -t tradingapp:latest .
```

### Docker Compose
```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop and remove
docker-compose down

# Remove volumes too
docker-compose down -v
```

### Kubernetes
```bash
# List resources
kubectl get all -l app=tradingapp

# Watch pods
kubectl get pods -w -l app=tradingapp

# Stream logs (all pods)
kubectl logs -f deployment/tradingapp

# Execute command in pod
kubectl exec -it <pod-name> -- /bin/bash

# Get events
kubectl get events --sort-by='.lastTimestamp'

# Resource usage
kubectl top nodes
kubectl top pods
```

---

## 💡 Common Tasks

### Update Kafka Brokers
```bash
kubectl set env deployment/tradingapp \
  KAFKA_BOOTSTRAP_SERVERS="kafka-1:9092,kafka-2:9092" --overwrite
```

### Change Flink Parallelism
```bash
kubectl set env deployment/tradingapp \
  FLINK_PARALLELISM=64 --overwrite
```

### Enable/Disable Feature
```bash
kubectl set env deployment/tradingapp \
  ENABLE_VALIDATION=false --overwrite
```

### Increase Cache Size
```bash
kubectl set env deployment/tradingapp \
  MAPPING_CACHE_SIZE=500000 --overwrite
```

### Rolling Restart
```bash
kubectl rollout restart deployment/tradingapp
```

### Rollback Deployment
```bash
kubectl rollout undo deployment/tradingapp
```

---

## 📚 Documentation

| Document | Content |
|----------|---------|
| `CONFIG_GUIDE.md` | Detailed configuration reference (400+ lines) |
| `DEPLOYMENT.md` | Deployment procedures and operations (450+ lines) |
| `ENHANCEMENTS_SUMMARY.md` | Overview of all improvements |
| `README.md` | This quick reference |

---

## ⚠️ Important Notes

1. **Always use Kubernetes Secrets** for sensitive data (passwords, API keys)
2. **Update ConfigMap and restart pod** for changes to take effect
3. **Environment variables override YAML** configuration
4. **Production profile** should always be used for production deployments
5. **Monitor metrics** regularly using Prometheus/Grafana
6. **Health checks** verify pod readiness before sending traffic

---

## 🆘 Troubleshooting

### Application won't start
```bash
# Check logs
kubectl logs <pod-name>

# Check events
kubectl describe pod <pod-name>

# Check resource availability
kubectl top nodes
```

### Configuration not applied
```bash
# Verify ConfigMap
kubectl get configmap tradingapp-env -o yaml

# Force pod restart
kubectl rollout restart deployment/tradingapp

# Check pod was recreated
kubectl get pods -l app=tradingapp
```

### Performance issues
1. Increase `FLINK_PARALLELISM`
2. Increase `KAFKA_BATCH_SIZE`
3. Increase resource limits in deployment
4. Monitor `kubectl top pods`

### Connection errors
1. Verify `KAFKA_BOOTSTRAP_SERVERS`
2. Verify `MONGO_URI`
3. Check pod logs for connection details
4. Verify network connectivity between pods

---

## ✅ Deployment Checklist

- [ ] Review and update all Kubernetes secrets
- [ ] Configure environment variables in ConfigMaps
- [ ] Verify Kafka and MongoDB connections
- [ ] Set appropriate resource limits
- [ ] Configure pod replicas for high availability
- [ ] Set up monitoring (Prometheus/Grafana)
- [ ] Configure alerting rules
- [ ] Test with staging profile first
- [ ] Plan rollback strategy
- [ ] Document any custom configurations

---

## 📞 Getting Help

1. Check `CONFIG_GUIDE.md` for property reference
2. Check `DEPLOYMENT.md` for operational procedures
3. Review inline code comments in `ConfigurationService.java`
4. Check pod logs: `kubectl logs -f <pod-name>`
5. Check events: `kubectl get events --sort-by='.lastTimestamp'`
6. Check health endpoints: `/actuator/health`

