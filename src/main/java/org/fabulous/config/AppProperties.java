package org.fabulous.config;

import java.io.Serializable;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties  implements Serializable {
    private KafkaProperties kafka = new KafkaProperties();
    private MappingProperties mapping = new MappingProperties();
    private ValidationProperties validation = new ValidationProperties();
    private DedupeProperties dedupe = new DedupeProperties();
    private AggregationProperties aggregation = new AggregationProperties();
    private FlinkProperties flink = new FlinkProperties();
    private MongoProperties mongo = new MongoProperties();

    public KafkaProperties getKafka() {
        return kafka;
    }

    public MappingProperties getMapping() {
        return mapping;
    }

    public ValidationProperties getValidation() {
        return validation;
    }

    public DedupeProperties getDedupe() {
        return dedupe;
    }

    public AggregationProperties getAggregation() {
        return aggregation;
    }

    public FlinkProperties getFlink() {
        return flink;
    }

    public MongoProperties getMongo() {
        return mongo;
    }

    public static class KafkaProperties implements Serializable{
        private String bootstrapServers = "localhost:9092";
        private String inputTopic = "fix-exec-report";
        private String outputTopic = "trade-compressed";
        private String groupId = "trade-fix-consumer";
        private int batchSize = 32;
        private long lingerMs = 100;
        private boolean enableAutoCommit = false;
        private String autoCommitInterval = "PT5S";
        private String sessionTimeout = "PT30S";
        private Map<String, String> properties = new HashMap<>();

        public String getBootstrapServers() {
            return bootstrapServers;
        }

        public void setBootstrapServers(String bootstrapServers) {
            this.bootstrapServers = bootstrapServers;
        }

        public String getInputTopic() {
            return inputTopic;
        }

        public void setInputTopic(String inputTopic) {
            this.inputTopic = inputTopic;
        }

        public String getOutputTopic() {
            return outputTopic;
        }

        public void setOutputTopic(String outputTopic) {
            this.outputTopic = outputTopic;
        }

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public long getLingerMs() {
            return lingerMs;
        }

        public void setLingerMs(long lingerMs) {
            this.lingerMs = lingerMs;
        }

        public boolean isEnableAutoCommit() {
            return enableAutoCommit;
        }

        public void setEnableAutoCommit(boolean enableAutoCommit) {
            this.enableAutoCommit = enableAutoCommit;
        }

        public String getAutoCommitInterval() {
            return autoCommitInterval;
        }

        public void setAutoCommitInterval(String autoCommitInterval) {
            this.autoCommitInterval = autoCommitInterval;
        }

        public String getSessionTimeout() {
            return sessionTimeout;
        }

        public void setSessionTimeout(String sessionTimeout) {
            this.sessionTimeout = sessionTimeout;
        }

        public Map<String, String> getProperties() {
            return properties;
        }

        public void setProperties(Map<String, String> properties) {
            this.properties = properties;
        }
    }

    public static class MappingProperties implements Serializable{
        private List<FieldMapping> fields = new ArrayList<>();
        private String fixDelimiter = "|";
        private boolean caseInsensitive = false;
        private boolean enableCache = true;
        private int cacheSize = 10000;
        private Map<String, String> defaultValues = new HashMap<>();

        public List<FieldMapping> getFields() {
            return fields;
        }

        public void setFields(List<FieldMapping> fields) {
            this.fields = fields;
        }

        public String getFixDelimiter() {
            return fixDelimiter;
        }

        public void setFixDelimiter(String fixDelimiter) {
            this.fixDelimiter = fixDelimiter;
        }

        public boolean isCaseInsensitive() {
            return caseInsensitive;
        }

        public void setCaseInsensitive(boolean caseInsensitive) {
            this.caseInsensitive = caseInsensitive;
        }

        public boolean isEnableCache() {
            return enableCache;
        }

        public void setEnableCache(boolean enableCache) {
            this.enableCache = enableCache;
        }

        public int getCacheSize() {
            return cacheSize;
        }

        public void setCacheSize(int cacheSize) {
            this.cacheSize = cacheSize;
        }

        public Map<String, String> getDefaultValues() {
            return defaultValues;
        }

        public void setDefaultValues(Map<String, String> defaultValues) {
            this.defaultValues = defaultValues;
        }

        public static class FieldMapping implements Serializable{
            private int tag;
            private String field;

            public int getTag() {
                return tag;
            }

            public void setTag(int tag) {
                this.tag = tag;
            }

            public String getField() {
                return field;
            }

            public void setField(String field) {
                this.field = field;
            }
        }
    }

    public static class ValidationProperties implements Serializable{
        private boolean enabled = true;
        private List<ValidatorConfig> validators = new ArrayList<>();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<ValidatorConfig> getValidators() {
            return validators;
        }

        public void setValidators(List<ValidatorConfig> validators) {
            this.validators = validators;
        }

        public static class ValidatorConfig implements Serializable{
            private String name;
            private String field;
            private String format;
            private Double min;

            public String getName() {
                return name;
            }

            public void setName(String name) {
                this.name = name;
            }

            public String getField() {
                return field;
            }

            public void setField(String field) {
                this.field = field;
            }

            public String getFormat() {
                return format;
            }

            public void setFormat(String format) {
                this.format = format;
            }

            public Double getMin() {
                return min;
            }

            public void setMin(Double min) {
                this.min = min;
            }
        }
    }

    public static class DedupeProperties implements Serializable{
        private boolean enabled = true;
        private Duration ttl = Duration.ofDays(2);

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getTtl() {
            return ttl;
        }

        public void setTtl(Duration ttl) {
            this.ttl = ttl;
        }
    }

    public static class AggregationProperties  implements Serializable{
        private boolean enabled = true;
        private String cron = "0 0 */2 * * *";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getCron() {
            return cron;
        }

        public void setCron(String cron) {
            this.cron = cron;
        }
    }

    public static class FlinkProperties implements Serializable{
        private int parallelism = 8;

        public int getParallelism() {
            return parallelism;
        }

        public void setParallelism(int parallelism) {
            this.parallelism = parallelism;
        }
    }

    public static class MongoProperties implements Serializable{
        private String uri = "mongodb://mongoadmin:secret@localhost:27017/trades";
        private String database = "trades";
        private String tradeCollection = "trades";
        private String dedupeCollection = "trade_dedupe";

        public String getUri() {
            return uri;
        }

        public void setUri(String uri) {
            this.uri = uri;
        }

        public String getDatabase() {
            return database;
        }

        public void setDatabase(String database) {
            this.database = database;
        }

        public String getTradeCollection() {
            return tradeCollection;
        }

        public void setTradeCollection(String tradeCollection) {
            this.tradeCollection = tradeCollection;
        }

        public String getDedupeCollection() {
            return dedupeCollection;
        }

        public void setDedupeCollection(String dedupeCollection) {
            this.dedupeCollection = dedupeCollection;
        }
    }
}
