package org.fabulous.flink;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import java.io.IOException;
import java.io.Serializable;

import org.apache.flink.api.connector.sink2.Sink;
import org.apache.flink.api.connector.sink2.SinkWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.bson.Document;
import org.fabulous.config.AppProperties;
import org.fabulous.domain.Trade;

public class MongoTradeSink implements Sink<Trade>, Serializable {
    private static final Logger log = LoggerFactory.getLogger(MongoTradeSink.class);
    private final MongoSinkConfig config;

    public MongoTradeSink(AppProperties properties) {
        this.config = new MongoSinkConfig(
            properties.getMongo().getUri(),
            properties.getMongo().getDatabase(),
            properties.getMongo().getTradeCollection()
        );
    }

    @Override
    public SinkWriter<Trade> createWriter(InitContext context) throws IOException {
        return new MongoTradeWriter(config);
    }

    private static class MongoTradeWriter implements SinkWriter<Trade> {
        private final MongoSinkConfig config;
        private final MongoClient client;
        private final MongoCollection<Document> collection;

        private MongoTradeWriter(MongoSinkConfig config) {
            this.config = config;
            this.client = MongoClients.create(config.uri());
            this.collection = client.getDatabase(config.database()).getCollection(config.collection());
        }

        @Override
        public void write(Trade trade, Context context) throws IOException {
            if (trade == null) {
                log.warn("Received null trade in sink. Dropping.");
                return;
            }
            Document doc = new Document();
            doc.put("execId", trade.getExecId());
            doc.put("clOrdId", trade.getClOrdId());
            doc.put("origClOrdId", trade.getOrigClOrdId());
            doc.put("symbol", trade.getSymbol());
            doc.put("tradeDate", trade.getTradeDate());
            doc.put("settleDate", trade.getSettleDate());
            doc.put("price", trade.getPrice());
            doc.put("quantity", trade.getQuantity());
            doc.put("execType", trade.getExecType());
            doc.put("canceled", trade.isCanceled());
            doc.put("rawFix", trade.getRawFix());
            doc.put("json", trade.getJson());
         //    doc.put("receivedAt", trade.getReceivedAt());

            if (trade.getExecId() != null && !trade.getExecId().isBlank()) {
                collection.updateOne(
                    Filters.eq("execId", trade.getExecId()),
                    new Document("$set", doc),
                    new UpdateOptions().upsert(true)
                );
            } else {
                log.warn("Trade missing execId; inserting without de-dupe. clOrdId={}", trade.getClOrdId());
                collection.insertOne(doc);
            }
            if (trade.isCanceled() && trade.getOrigClOrdId() != null) {
                collection.updateMany(
                    Filters.eq("clOrdId", trade.getOrigClOrdId()),
                    Updates.set("canceled", true)
                );
            }
        }

        @Override
        public void flush(boolean endOfInput) {
            // Mongo insertOne is already immediate. No-op.
        }

        @Override
        public void close() {
            client.close();
        }
    }

    private record MongoSinkConfig(String uri, String database, String collection) implements Serializable {}
}
