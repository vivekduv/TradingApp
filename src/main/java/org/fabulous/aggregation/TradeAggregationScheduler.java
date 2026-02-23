package org.fabulous.aggregation;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import jakarta.annotation.PreDestroy;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.bson.Document;
import org.fabulous.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.Fields;
import org.springframework.data.mongodb.core.aggregation.GroupOperation;
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;

@Component
public class TradeAggregationScheduler {
    private static final Logger log = LoggerFactory.getLogger(TradeAggregationScheduler.class);

    private final AppProperties properties;
    private final MongoTemplate mongoTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private KafkaProducer<String, String> producer;

    public TradeAggregationScheduler(AppProperties properties, MongoTemplate mongoTemplate) {
        this.properties = properties;
        this.mongoTemplate = mongoTemplate;
        this.producer = createProducer();
    }

    @Scheduled(cron = "${app.aggregation.cron}")
    public void aggregate() throws Exception {
        if (!properties.getAggregation().isEnabled()) {
            return;
        }
        List<AggregationResult> results = fetchAggregates();
        for (AggregationResult result : results) {
            String payload = objectMapper.writeValueAsString(result);
            producer.send(new ProducerRecord<>(
                properties.getKafka().getOutputTopic(),
                result.getSymbol(),
                payload
            ));
        }
        producer.flush();
        log.info("Published {} aggregated trades", results.size());
    }

    private List<AggregationResult> fetchAggregates() {
        GroupOperation group = group(Fields.from(
                Fields.field("symbol", "symbol"),
                Fields.field("tradeDate", "tradeDate"),
                Fields.field("settleDate", "settleDate")
            ))
            .sum("quantity").as("sumQuantity")
            .sum("pxQty").as("sumPxQty");

        org.springframework.data.mongodb.core.aggregation.Aggregation aggregation = newAggregation(
            match(Criteria.where("canceled").ne(true)),
            project("symbol", "tradeDate", "settleDate", "quantity", "price")
                .and(ArithmeticOperators.Multiply.valueOf("price").multiplyBy("quantity")).as("pxQty"),
            group
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(
            aggregation,
            properties.getMongo().getTradeCollection(),
            Document.class
        );

        List<AggregationResult> output = new ArrayList<>();
        for (Document doc : results.getMappedResults()) {
            Document id = (Document) doc.get("_id");
            BigDecimal sumQty = toBigDecimal(doc.get("sumQuantity"));
            BigDecimal sumPxQty = toBigDecimal(doc.get("sumPxQty"));
            BigDecimal avg = BigDecimal.ZERO;
            if (sumQty.compareTo(BigDecimal.ZERO) > 0) {
                avg = sumPxQty.divide(sumQty, 6, RoundingMode.HALF_UP);
            }
            output.add(new AggregationResult(
                id.getString("symbol"),
                id.getString("tradeDate"),
                id.getString("settleDate"),
                sumQty,
                avg
            ));
        }
        return output;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        return new BigDecimal(value.toString());
    }

    private KafkaProducer<String, String> createProducer() {
        Properties props = new Properties();
        props.put("bootstrap.servers", properties.getKafka().getBootstrapServers());
        props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.putAll(properties.getKafka().getProperties());
        return new KafkaProducer<>(props);
    }

    @PreDestroy
    public void close() {
        if (producer != null) {
            producer.close();
        }
    }
}
