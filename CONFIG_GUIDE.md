# TradingApp Configuration Guide

## Overview

TradingApp is now highly configurable and dynamic. All configuration can be externalized and managed through:

1. **Application YAML files** - for application-level settings
2. **Environment variables** - for dynamic runtime overrides
3. **Kubernetes ConfigMaps and Secrets** - for containerized deployments
4. **ConfigurationService** - for runtime dynamic updates without restart

## Configuration Hierarchy

The application supports multiple profiles for different environments:

- **development** (default) - For local development
- **staging** - For staging/pre-production
- **prod** - For production

### Activating Profiles

```bash
# Using environment variable (Kubernetes)
export SPRING_PROFILES_ACTIVE=prod

# Using command line
java -jar app.jar --spring.profiles.active=prod

# Using application.yml
spring:
  profiles:
    active: prod
```

## Configuration Properties

### Application Metadata

```yaml
app:
  environment: "production"        # Current environment
  applicationName: "TradingApp"    # Application name
  version: "1.0.0"                # Version number
```

### Logging Configuration

```yaml
app:
  logging:
    level: "INFO"                        # Log level: DEBUG, INFO, WARN, ERROR
    enableMetrics: true                  # Enable metrics logging
    enableDebugLogging: false            # Enable debug logging
    maxLogFileSize: 52428800            # Max log file size (50MB)
```

**Environment Variables:**
- `LOGGING_LEVEL` - Override log level

### Kafka Configuration

```yaml
app:
  kafka:
    bootstrapServers: "localhost:9092"   # Kafka broker addresses
    inputTopic: "fix-exec-report"       # Input topic name
    outputTopic: "trade-compressed"     # Output topic name
    groupId: "trade-fix-consumer"       # Consumer group ID
    batchSize: 32                       # Batch size for records
    lingerMs: 100                       # Linger time in milliseconds
    enableAutoCommit: false             # Enable auto-commit offsets
    autoCommitInterval: "PT5S"          # Auto-commit interval
    sessionTimeout: "PT30S"             # Session timeout
    properties:
      acks: "all"                       # Acks configuration
      compression.type: "snappy"        # Compression type
```

**Environment Variables:**
- `KAFKA_BOOTSTRAP_SERVERS` - Kafka brokers
- `KAFKA_INPUT_TOPIC` - Input topic
- `KAFKA_OUTPUT_TOPIC` - Output topic
- `KAFKA_GROUP_ID` - Consumer group
- `KAFKA_BATCH_SIZE` - Batch size
- `KAFKA_LINGER_MS` - Linger time

### Mapping Configuration

```yaml
app:
  mapping:
    fixDelimiter: "|"                   # FIX message delimiter
    caseInsensitive: false              # Case-insensitive matching
    enableCache: true                   # Enable mapping cache
    cacheSize: 10000                    # Cache size
    defaultValues:                      # Default values for missing fields
      counterparty: "UNKNOWN"
      venue: "UNKNOWN"
    fields:                             # FIX field mappings
      - tag: 17
        field: execId
      # ... more fields
```

### Validation Configuration

```yaml
app:
  validation:
    enabled: true                       # Enable/disable validation
    validators:
      - name: tradeDate
        field: tradeDate
        format: "yyyyMMdd"
      - name: price
        field: price
        min: 0.001
      # ... more validators
```

**Environment Variables:**
- `ENABLE_VALIDATION` - Enable/disable validation

### Deduplication Configuration

```yaml
app:
  dedupe:
    enabled: true                       # Enable/disable deduplication
    ttl: "PT72H"                        # TTL for dedupe records (ISO 8601 duration)
```

**Environment Variables:**
- `ENABLE_DEDUPLICATION` - Enable/disable deduplication

### Aggregation Configuration

```yaml
app:
  aggregation:
    enabled: true                       # Enable/disable aggregation
    cron: "0 0 * * * *"                # Cron expression for aggregation schedule
```

**Environment Variables:**
- `ENABLE_AGGREGATION` - Enable/disable aggregation

### Flink Configuration

```yaml
app:
  flink:
    parallelism: 32                     # Parallelism level
```

**Environment Variables:**
- `FLINK_PARALLELISM` - Set Flink parallelism

### MongoDB Configuration

```yaml
app:
  mongo:
    uri: "mongodb://user:pass@host:27017"
    database: "trades"                 # Database name
    tradeCollection: "trades"          # Trade collection name
    dedupeCollection: "trade_dedupe"  # Dedupe collection name
```

**Environment Variables:**
- `MONGO_URI` - MongoDB connection URI
- `MONGO_DATABASE` - Database name
- `MONGO_TRADE_COLLECTION` - Trade collection
- `MONGO_DEDUPE_COLLECTION` - Dedupe collection

### Metrics Configuration

```yaml
app:
  metrics:
    enabled: true                       # Enable/disable metrics
    metricsPort: "9090"                # Metrics port
    reportingInterval: "PT30S"         # Reporting interval
    enableJvm: true                    # Enable JVM metrics
    enableProcess: true                # Enable process metrics
```

**Environment Variables:**
- `ENABLE_METRICS` - Enable/disable metrics

### Feature Flags

```yaml
app:
  featureFlags:
    enableDeduplication: true          # Feature flag control
    enableValidation: true
    enableAggregation: true
    enableMetrics: true
    customFlags:                       # Custom feature flags
      useV2Mapping: false
      enableAsyncProcessing: false
```

## Using ConfigurationService

The `ConfigurationService` provides thread-safe runtime configuration updates:

```java
@Autowired
private ConfigurationService configService;

// Get current configuration
AppProperties.KafkaProperties kafkaConfig = configService.getKafkaConfig();

// Update Kafka bootstrap servers dynamically
configService.updateKafkaBootstrapServers("new-kafka-host:9092");

// Update mapping cache
configService.updateMappingCache(true, 50000);

// Update validation enabled state
configService.updateValidationEnabled(true);

// Update Flink parallelism
configService.updateFlinkParallelism(16);

// Check feature flags
boolean isDeduplicationEnabled = configService.isDeduplicationEnabled();
boolean isCustomFeatureEnabled = configService.isFeatureEnabled("useV2Mapping");

// Check environment
boolean isProduction = configService.isProduction();
```

## Kubernetes Deployment

### 1. Create Secrets

```bash
kubectl apply -f k8s/tradingapp-secrets.yaml
```

### 2. Create ConfigMaps and RBAC

```bash
kubectl apply -f k8s/tradingapp-env-configmap.yaml
```

### 3. Create Deployment

```bash
kubectl apply -f k8s/tradingapp-deployment.yaml
```

### 4. Create Service

```bash
kubectl apply -f k8s/tradingapp-service.yaml
```

### Update Environment Variables at Runtime

To update environment variables:

```bash
# Edit ConfigMap
kubectl edit configmap tradingapp-env

# Apply changes - deployment will rolling update
kubectl rollout restart deployment/tradingapp

# Check rollout status
kubectl rollout status deployment/tradingapp
```

## Local Development

### Using application.yml

```bash
# Run with development profile
./gradlew bootRun --args='--spring.profiles.active=development'
```

### Using environment variables

```bash
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export MONGO_URI=mongodb://localhost:27017/trades
./gradlew bootRun
```

### Using Docker

```bash
# Build image
docker build -t tradingapp:latest .

# Run container with environment variables
docker run -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
           -e MONGO_URI=mongodb://mongo:27017 \
           -v $(pwd)/src/main/resources:/config \
           tradingapp:latest
```

## Configuration Priority (Highest to Lowest)

1. System properties (command line `-D` flags)
2. Environment variables
3. Application YAML files (profile-specific first, then default)
4. Application defaults in code

## Health Checks

The application exposes Spring Actuator endpoints for health checks:

```bash
# Overall health
curl http://localhost:8080/actuator/health

# Readiness probe
curl http://localhost:8080/actuator/health/readiness

# Liveness probe
curl http://localhost:8080/actuator/health/liveness

# Configuration details
curl http://localhost:8080/actuator/configprops
```

## Performance Tuning Tips

### Development Environment
- Use smaller `cacheSize` (10000) for lower memory
- Use lower `parallelism` (8) for resource efficiency
- Enable `enableDebugLogging` for troubleshooting

### Staging Environment
- Use moderate `cacheSize` (50000)
- Use moderate `parallelism` (16)
- Disable `enableDebugLogging` to reduce overhead

### Production Environment
- Use large `cacheSize` (100000) for better performance
- Use high `parallelism` (32+) for throughput
- Keep `enableDebugLogging` disabled
- Use `snappy` compression for Kafka
- Enable all feature flags for maximum features

## Monitoring and Observability

Access metrics at: `http://<host>:9090/metrics`

Key metrics to monitor:
- `flink_taskmanager_job_task_operator_watermark`
- `kafka_producer_record_send_latency`
- `mongodb_command_duration`
- `jvm_memory_used_bytes`

## Security Best Practices

1. **Never commit secrets** - Use Kubernetes Secrets instead
2. **Use environment variables** for sensitive data
3. **Enable SSL/TLS** for MongoDB connections in production
4. **Use SASL authentication** for Kafka in production
5. **Rotate credentials regularly**
6. **Use non-root containers** (enforced in deployment)
7. **Enable Pod Security Policies**

## Troubleshooting

### Configuration not being applied

1. Check if correct profile is active: `curl http://localhost:8080/actuator/env`
2. Verify ConfigMap is mounted: `kubectl describe pod <pod-name>`
3. Check application logs: `kubectl logs -f <pod-name>`

### Dynamic updates not taking effect

1. ConfigurationService updates are thread-safe but in-memory only
2. For persistent changes, update ConfigMaps and restart pod
3. Check that the service is actually using ConfigurationService

### Performance issues

1. Increase `cacheSize` if cache misses are high
2. Increase `parallelism` for Flink jobs
3. Adjust `batchSize` and `lingerMs` for Kafka
4. Monitor heap usage and adjust JVM options

## References

- [Spring Boot Configuration Properties](https://docs.spring.io/spring-boot/docs/current/reference/html/application-properties.html)
- [Spring Profiles](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.profiles)
- [Kubernetes ConfigMaps](https://kubernetes.io/docs/concepts/configuration/configmap/)
- [Kubernetes Secrets](https://kubernetes.io/docs/concepts/configuration/secret/)
- [ISO 8601 Duration Format](https://en.wikipedia.org/wiki/ISO_8601#Durations)

