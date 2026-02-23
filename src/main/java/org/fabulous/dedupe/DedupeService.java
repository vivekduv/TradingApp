package org.fabulous.dedupe;

import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import java.time.Instant;
import java.util.Map;
import org.bson.Document;

public class DedupeService {
    private final MongoCollection<Document> collection;
    private final long ttlSeconds;
    private boolean indexReady;

    public DedupeService(MongoCollection<Document> collection, long ttlSeconds) {
        this.collection = collection;
        this.ttlSeconds = ttlSeconds;
    }

    public boolean register(String execId) {
        if (execId == null || execId.isBlank()) {
            return false;
        }
        ensureIndexes();
        try {
            collection.insertOne(new Document(Map.of(
                "execId", execId,
                "createdAt", Instant.now()
            )));
            return true;
        } catch (MongoWriteException ex) {
            if (ex.getError() != null && ex.getError().getCode() == 11000) {
                return false;
            }
            throw ex;
        }
    }

    private void ensureIndexes() {
        if (indexReady) {
            return;
        }
        IndexOptions options = new IndexOptions().unique(true);
        collection.createIndex(Indexes.ascending("execId"), options);
        if (ttlSeconds > 0) {
            IndexOptions ttlOptions = new IndexOptions().expireAfter(ttlSeconds, java.util.concurrent.TimeUnit.SECONDS);
            collection.createIndex(Indexes.ascending("createdAt"), ttlOptions);
        }
        indexReady = true;
    }
}
