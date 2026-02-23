# Configuration Migration Guide

## Migration Path: Legacy → New Configuration System

This guide helps you migrate from the old limited configuration to the new externalized, dynamic configuration system.

---

## 🔄 Before & After Comparison

### OLD SYSTEM (Limited)
```yaml
# Single application.yml with hardcoded values
app:
  kafka:
    bootstrapServers: "localhost:9092"
    inputTopic: "fix-exec-report"
  mongo:
    uri: "mongodb://mongoadmin:secret@localhost:27017/admin"
```

**Limitations:**
- ❌ Hardcoded values
- ❌ No environment-specific configurations
- ❌ Changes require code modification
- ❌ No runtime updates possible
- ❌ No monitoring capabilities
- ❌ No feature flags

### NEW SYSTEM (Comprehensive)
```yaml
# Multiple profiles + environment variables
app:
  environment: "production"
  logging:
    level: "INFO"
  kafka:
    bootstrapServers: "${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}"
    batchSize: 128
    lingerMs: 50
  mapping:
    enableCache: true
    cacheSize: 100000
  metrics:
    enabled: true
  featureFlags:
    enableDeduplication: true
    enableValidation: true
```

**Improvements:**
- ✅ Fully externalized
- ✅ Three environment profiles
- ✅ Environment variable support
- ✅ Runtime configuration service
- ✅ Comprehensive monitoring
- ✅ Feature flags
- ✅ Performance tuning options

---

## 📝 Step-by-Step Migration

### Step 1: Update build.gradle

Add the new dependencies:

```groovy
dependencies {
    // ... existing dependencies ...
    
    // NEW: Actuator for monitoring
    implementation 'org.springframework.boot:spring-boot-starter-actuator'
    
    // NEW: Metrics and monitoring
    implementation 'io.micrometer:micrometer-registry-prometheus'
    implementation 'io.micrometer:micrometer-core'
}
```

Then rebuild:
```bash
./gradlew clean build
```

### Step 2: Update application.yml

Replace minimal configuration with comprehensive defaults:

```yaml
app:
  # NEW: Metadata
  environment: "development"
  applicationName: "TradingApp"
  version: "1.0.0"
  
  # NEW: Logging configuration
  logging:
    level: "INFO"
    enableMetrics: true
    enableDebugLogging: false
    maxLogFileSize: 10485760
  
  # EXISTING: Kafka (with NEW fields)
  kafka:
    bootstrapServers: "localhost:9092"
    inputTopic: "fix-exec-report"
    outputTopic: "trade-compressed"
    groupId: "trade-fix-consumer"
    batchSize: 32                    # NEW
    lingerMs: 100                    # NEW
    enableAutoCommit: false          # NEW
    autoCommitInterval: "PT5S"       # NEW
    sessionTimeout: "PT30S"          # NEW
  
  # EXISTING: Mapping (with NEW fields)
  mapping:
    fixDelimiter: "|"
    caseInsensitive: false           # NEW
    enableCache: true                # NEW
    cacheSize: 10000                 # NEW
    defaultValues:                   # NEW
      counterparty: "UNKNOWN"
    fields: [...]
  
  # EXISTING: Validation (unchanged)
  validation:
    enabled: false
    validators: [...]
  
  # EXISTING: Dedupe (unchanged)
  dedupe:
    enabled: true
    ttl: "PT48H"
  
  # EXISTING: Aggregation (unchanged)
  aggregation:
    enabled: true
    cron: "0 0 */2 * * *"
  
  # EXISTING: Flink (unchanged)
  flink:
    parallelism: 8
  
  # EXISTING: Mongo (unchanged)
  mongo:
    uri: "mongodb://mongoadmin:secret@localhost:27017/admin"
    database: "trades"
    tradeCollection: "trades"
    dedupeCollection: "trade_dedupe"
  
  # NEW: Metrics configuration
  metrics:
    enabled: true
    metricsPort: "9090"
    reportingInterval: "PT1M"
    enableJvm: true
    enableProcess: true
  
  # NEW: Feature flags
  featureFlags:
    enableDeduplication: true
    enableValidation: false
    enableAggregation: true
    enableMetrics: true
    customFlags:
      useV2Mapping: false
      enableAsyncProcessing: false

# NEW: Actuator configuration
management:
  endpoints:
    web:
      exposure:
        include: "health,info,metrics,configprops,env"
  endpoint:
    health:
      show-details: "always"
  metrics:
    export:
      prometheus:
        enabled: true
```

### Step 3: Add ConfigurationService

Create new file: `src/main/java/org/fabulous/config/ConfigurationService.java`

This service provides thread-safe runtime configuration updates. The implementation is already provided in the enhanced codebase.

### Step 4: Update Code to Use ConfigurationService

**OLD:**
```java
@Autowired
private AppProperties appProperties;

public void processData() {
    String inputTopic = appProperties.getKafka().getInputTopic();
    // ... use hardcoded configuration
}
```

**NEW:**
```java
@Autowired
private ConfigurationService configService;

public void processData() {
    String inputTopic = configService.getKafkaConfig().getInputTopic();
    // ... use dynamic configuration
    
    // Can update at runtime if needed
    if (someCondition) {
        configService.updateMappingCache(true, 50000);
    }
}
```

### Step 5: Create Environment-Specific Profiles

Create `application-prod.yml`:
```yaml
app:
  environment: "production"
  kafka:
    batchSize: 128
    lingerMs: 50
  flink:
    parallelism: 32
  mapping:
    cacheSize: 100000
```

Create `application-staging.yml`:
```yaml
app:
  environment: "staging"
  kafka:
    batchSize: 64
  flink:
    parallelism: 16
  mapping:
    cacheSize: 50000
```

### Step 6: Update Kubernetes Deployment

**OLD:**
```yaml
apiVersion: apps/v1
kind: Deployment
spec:
  template:
    spec:
      containers:
        - env:
            - name: SPRING_CONFIG_LOCATION
              value: file:/config/application.yml
```

**NEW:**
```yaml
apiVersion: apps/v1
kind: Deployment
spec:
  template:
    spec:
      containers:
        - env:
            - name: SPRING_CONFIG_LOCATION
              value: file:/config/application.yml
            - name: SPRING_PROFILES_ACTIVE
              valueFrom:
                configMapKeyRef:
                  name: tradingapp-env
                  key: SPRING_PROFILES_ACTIVE
            - name: KAFKA_BOOTSTRAP_SERVERS
              valueFrom:
                configMapKeyRef:
                  name: tradingapp-env
                  key: KAFKA_BOOTSTRAP_SERVERS
            - name: MONGO_URI
              valueFrom:
                secretKeyRef:
                  name: tradingapp-secrets
                  key: mongo-uri
            # ... more environment variables
```

### Step 7: Create Kubernetes ConfigMaps and Secrets

Apply provided manifests:
```bash
kubectl apply -f k8s/tradingapp-env-configmap.yaml
kubectl apply -f k8s/tradingapp-secrets.yaml
kubectl apply -f k8s/tradingapp-configmap.yaml
```

### Step 8: Update Deployment

```bash
kubectl apply -f k8s/tradingapp-deployment.yaml
```

### Step 9: Verify Migration

```bash
# Check application started
kubectl logs -f deployment/tradingapp

# Check configuration is loaded
curl http://localhost:8080/actuator/configprops

# Check metrics are available
curl http://localhost:8080/actuator/metrics

# Check health
curl http://localhost:8080/actuator/health
```

---

## 🧪 Testing Migration

### 1. Local Development Testing

```bash
# Test with environment variables
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export MONGO_URI=mongodb://localhost:27017
export FLINK_PARALLELISM=4
./gradlew bootRun

# Test with profile
./gradlew bootRun --args='--spring.profiles.active=development'

# Test with production profile
./gradlew bootRun --args='--spring.profiles.active=prod'
```

### 2. Docker Compose Testing

```bash
# Full stack test
docker-compose up -d

# Check logs
docker-compose logs -f tradingapp

# Verify endpoints
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/configprops

# Stop
docker-compose down
```

### 3. Kubernetes Testing

```bash
# Deploy to test namespace
kubectl create namespace test
kubectl config set-context --current --namespace=test

# Apply manifests
kubectl apply -f k8s/tradingapp-secrets.yaml
kubectl apply -f k8s/tradingapp-env-configmap.yaml
kubectl apply -f k8s/tradingapp-configmap.yaml
kubectl apply -f k8s/tradingapp-deployment.yaml
kubectl apply -f k8s/tradingapp-service.yaml

# Verify
kubectl get all -l app=tradingapp
kubectl logs -f deployment/tradingapp

# Test endpoints
kubectl port-forward svc/tradingapp 8080:8080
curl http://localhost:8080/actuator/health

# Cleanup
kubectl delete namespace test
```

---

## 🔄 Rollback Plan

If issues arise, rollback is simple:

```bash
# Git rollback to previous state
git log --oneline
git revert <commit-hash>

# Kubernetes rollback
kubectl rollout undo deployment/tradingapp
kubectl rollout history deployment/tradingapp

# Docker Compose rollback
docker-compose down
git checkout HEAD~1  # Go to previous version
docker-compose up -d
```

---

## ✅ Post-Migration Checklist

- [ ] All services start without errors
- [ ] Actuator endpoints are accessible
- [ ] Health checks pass
- [ ] Metrics are being collected
- [ ] Configuration properties are loaded correctly
- [ ] Environment variables override YAML
- [ ] Feature flags work as expected
- [ ] Runtime updates via ConfigurationService work
- [ ] Kubernetes manifests deploy successfully
- [ ] Monitoring shows no issues
- [ ] Performance is equivalent or better
- [ ] Documentation is updated

---

## 🐛 Common Issues & Solutions

### Issue: "ConfigurationService not found"
**Solution:** Ensure `@EnableConfigurationProperties(AppProperties.class)` is in main class

### Issue: "Actuator endpoints not accessible"
**Solution:** Check `management.endpoints.web.exposure.include` in application.yml

### Issue: "Environment variables not overriding YAML"
**Solution:** Ensure environment variable names follow pattern (e.g., `KAFKA_BOOTSTRAP_SERVERS`)

### Issue: "Pod not starting in Kubernetes"
**Solution:** Verify ConfigMaps and Secrets exist: `kubectl get configmap,secret`

### Issue: "Feature flags not working"
**Solution:** Check ConfigurationService is properly injected and used in relevant components

---

## 📚 Related Documentation

- **CONFIG_GUIDE.md** - Complete configuration reference
- **DEPLOYMENT.md** - Deployment procedures
- **QUICK_REFERENCE.md** - Quick command reference
- **ENHANCEMENTS_SUMMARY.md** - Overview of changes

---

## ⏱️ Migration Timeline

- **Phase 1** (Day 1): Update dependencies, AppProperties
- **Phase 2** (Day 2): Add ConfigurationService, update code
- **Phase 3** (Day 3): Create profiles and test locally
- **Phase 4** (Day 4-5): Kubernetes deployment and testing
- **Phase 5** (Day 6): Production rollout with monitoring

---

## 🎓 Learning Resources

1. **Spring Boot Configuration**: https://docs.spring.io/spring-boot/docs/current/reference/
2. **Spring Profiles**: https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.profiles
3. **Kubernetes ConfigMaps**: https://kubernetes.io/docs/concepts/configuration/configmap/
4. **Prometheus Metrics**: https://prometheus.io/docs/introduction/overview/
5. **Spring Actuator**: https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html

Your migration is complete! 🚀

