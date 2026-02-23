package org.fabulous.flink;

import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

import java.util.ArrayList;
import java.util.List;
import org.fabulous.config.AppProperties;
import org.fabulous.mapping.TradeMappingRegistry;
import org.fabulous.validation.ValidationRegistry;
import org.springframework.stereotype.Component;

@Component
public class FlinkJobRunner {
    private final AppProperties properties;

    public FlinkJobRunner(AppProperties properties) {
        this.properties = properties;
    }

    public void start() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(properties.getFlink().getParallelism());

        List<String> topics = parseTopics(properties.getKafka().getInputTopic());
        KafkaSource<String> source = KafkaSource.<String>builder()
            .setBootstrapServers(properties.getKafka().getBootstrapServers())
            .setTopics(topics)
            .setGroupId(properties.getKafka().getGroupId())
            .setStartingOffsets(OffsetsInitializer.latest())
            .setValueOnlyDeserializer(new SafeStringSchema())
            .build();

        TradeMappingRegistry mappingRegistry = new TradeMappingRegistry(properties.getMapping());
        ValidationRegistry validationRegistry = new ValidationRegistry(properties.getValidation());

        env.fromSource(source, WatermarkStrategy.noWatermarks(), "fix-kafka-source")
            .filter(value -> value != null && !value.isBlank())
            .flatMap(new FixToTradeFlatMap(
                properties,
                mappingRegistry.build(),
                validationRegistry.build()
            ))
            .sinkTo(new MongoTradeSink(properties));

        env.execute("fix-trade-ingestion");
    }

    private List<String> parseTopics(String raw) {
        List<String> topics = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return topics;
        }
        for (String part : raw.split(",")) {
            String topic = part.trim();
            if (!topic.isEmpty()) {
                topics.add(topic);
            }
        }
        return topics;
    }
}
