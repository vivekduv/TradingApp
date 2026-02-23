package org.fabulous.flink;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;

import java.io.Serializable;
import java.util.List;
import org.apache.flink.api.common.functions.RichFlatMapFunction;
import org.apache.flink.api.common.functions.OpenContext;
import org.apache.flink.util.Collector;
import org.bson.Document;
import org.fabulous.config.AppProperties;
import org.fabulous.dedupe.DedupeService;
import org.fabulous.domain.Trade;
import org.fabulous.fix.FixMessage;
import org.fabulous.fix.FixParser;
import org.fabulous.mapping.TradeMapper;
import org.fabulous.validation.ValidationResult;
import org.fabulous.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FixToTradeFlatMap extends RichFlatMapFunction<String, Trade>  {
    private static final Logger log = LoggerFactory.getLogger(FixToTradeFlatMap.class);

    private final AppProperties properties;
    private final TradeMapper mapper;
    private final List<Validator> validators;
    private transient FixParser parser;
    private transient MongoClient mongoClient;
    private transient DedupeService dedupeService;
    private transient ObjectMapper objectMapper;

    public FixToTradeFlatMap(AppProperties properties, TradeMapper mapper, List<Validator> validators) {
        this.properties = properties;
        this.mapper = mapper;
        this.validators = validators;
    }

    @Override
    public void open(OpenContext openContext) {
        parser = new FixParser(properties.getMapping().getFixDelimiter());
        objectMapper = new ObjectMapper();
       objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        //if (properties.getDedupe().isEnabled()) {
            mongoClient = MongoClients.create(properties.getMongo().getUri());
            MongoCollection<Document> collection = mongoClient
                .getDatabase(properties.getMongo().getDatabase())
                .getCollection(properties.getMongo().getDedupeCollection());
            long ttlSeconds = properties.getDedupe().getTtl().getSeconds();
            dedupeService = new DedupeService(collection, ttlSeconds);
        //}
    }

    @Override
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }

    @Override
    public void flatMap(String value, Collector<Trade> out) throws Exception {
        FixMessage message;
        try {
            message = parser.parse(value);
        } catch (Exception ex) {
            log.warn("Failed to parse FIX message. Dropping. rawFix={}", value, ex);
            return;
        }
        String execId = message.get(17);
        if (execId == null || execId.isBlank()) {
            log.warn("Missing execId (tag 17). Dropping message. rawFix={}", value);
            return;
        }
//        if (properties.getDedupe().isEnabled()) {
//            boolean accepted = dedupeService.register(execId);
//            //if (!accepted) {
//              //  log.warn("Duplicate execId {} received. Dropping.", execId);
//             //   return;
//            //}
//        }

        Trade trade;
        try {
            trade = mapper.map(message);
        } catch (Exception ex) {
            log.warn("Failed to map FIX to Trade for execId {}. Dropping.", execId, ex);
            return;
        }
        if (trade == null) {
            log.warn("Mapper returned null Trade for execId {}. Dropping.", execId);
            return;
        }
        trade.setExecId(execId);
        if (trade.getRawFix() == null) {
            trade.setRawFix(value);
        }
        if ("4".equals(trade.getExecType())) {
            trade.setCanceled(true);
        }
        try {
          //  trade.setJson(objectMapper.writeValueAsString(trade));
        } catch (Exception ex) {
            log.warn("Failed to serialize Trade to JSON for execId {}. Dropping.", execId, ex);
            return;
        }

        if (properties.getValidation().isEnabled()) {
            for (Validator validator : validators) {
                ValidationResult result = validator.validate(trade);
                if (!result.isValid()) {
                    log.warn("Validation failed for execId {}: {}", execId, result.getMessage());
                    return;
                }
            }
        }
        out.collect(trade);
    }
}
