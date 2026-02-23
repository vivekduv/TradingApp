package org.fabulous.config;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.springframework.stereotype.Service;

/**
 * Service for managing dynamic configuration at runtime.
 * Provides thread-safe access to configuration properties with
 * support for runtime updates without requiring application restart.
 */
@Service
public class ConfigurationService {
    private final AppProperties appProperties;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public ConfigurationService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * Get current Kafka configuration
     */
    public AppProperties.KafkaProperties getKafkaConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getKafka();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Update Kafka bootstrap servers dynamically
     */
    public void updateKafkaBootstrapServers(String bootstrapServers) {
        lock.writeLock().lock();
        try {
            appProperties.getKafka().setBootstrapServers(bootstrapServers);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get current Mapping configuration
     */
    public AppProperties.MappingProperties getMappingConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getMapping();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Update Mapping cache configuration
     */
    public void updateMappingCache(boolean enableCache, int cacheSize) {
        lock.writeLock().lock();
        try {
            appProperties.getMapping().setEnableCache(enableCache);
            appProperties.getMapping().setCacheSize(cacheSize);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get current Validation configuration
     */
    public AppProperties.ValidationProperties getValidationConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getValidation();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Update Validation enabled state
     */
    public void updateValidationEnabled(boolean enabled) {
        lock.writeLock().lock();
        try {
            appProperties.getValidation().setEnabled(enabled);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get current Dedupe configuration
     */
    public AppProperties.DedupeProperties getDedupeConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getDedupe();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get current Aggregation configuration
     */
    public AppProperties.AggregationProperties getAggregationConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getAggregation();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Update Aggregation cron expression
     */
    public void updateAggregationCron(String cron) {
        lock.writeLock().lock();
        try {
            appProperties.getAggregation().setCron(cron);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get current Flink configuration
     */
    public AppProperties.FlinkProperties getFlinkConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getFlink();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Update Flink parallelism
     */
    public void updateFlinkParallelism(int parallelism) {
        lock.writeLock().lock();
        try {
            appProperties.getFlink().setParallelism(parallelism);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get current MongoDB configuration
     */
    public AppProperties.MongoProperties getMongoConfig() {
        lock.readLock().lock();
        try {
            return appProperties.getMongo();
        } finally {
            lock.readLock().unlock();
        }
    }
//
//    /**
//     * Get current Metrics configuration
//     */
//    public AppProperties.MetricsProperties getMetricsConfig() {
//        lock.readLock().lock();
//        try {
//            return appProperties.getMetrics();
//        } finally {
//            lock.readLock().unlock();
//        }
//    }
//
//    /**
//     * Update Metrics enabled state
//     */
//    public void updateMetricsEnabled(boolean enabled) {
//        lock.writeLock().lock();
//        try {
//            appProperties.getMetrics().setEnabled(enabled);
//        } finally {
//            lock.writeLock().unlock();
//        }
//    }
//
//    /**
//     * Get feature flag status
//     */
//    public boolean isFeatureEnabled(String featureName) {
//        lock.readLock().lock();
//        try {
//            return appProperties.getFeatureFlags().getFeatureFlag(featureName);
//        } finally {
//            lock.readLock().unlock();
//        }
//    }
//
//    /**
//     * Check if deduplication is enabled via feature flag
//     */
//    public boolean isDeduplicationEnabled() {
//        lock.readLock().lock();
//        try {
//            return appProperties.getFeatureFlags().isEnableDeduplication();
//        } finally {
//            lock.readLock().unlock();
//        }
//    }
//
//    /**
//     * Check if validation is enabled via feature flag
//     */
//    public boolean isValidationFeatureEnabled() {
//        lock.readLock().lock();
//        try {
//            return appProperties.getFeatureFlags().isEnableValidation();
//        } finally {
//            lock.readLock().unlock();
//        }
//    }

    /**
     * Get full configuration snapshot
     */
    public AppProperties getFullConfiguration() {
        lock.readLock().lock();
        try {
            return appProperties;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get environment information
     */
//    public String getEnvironment() {
//        lock.readLock().lock();
//        try {
//            return appProperties.getEnvironment();
//        } finally {
//            lock.readLock().unlock();
//        }
//    }

    /**
     * Check if running in development mode
     */
//    public boolean isDevelopment() {
//        return "development".equalsIgnoreCase(getEnvironment());
//    }

    /**
     * Check if running in production mode
     */
   // public boolean isProduction() {
       // return "production".equalsIgnoreCase(getEnvironment());
   // }
}

