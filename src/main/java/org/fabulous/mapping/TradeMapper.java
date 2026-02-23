package org.fabulous.mapping;

import java.io.Serializable;
import java.util.Map;
import org.fabulous.domain.Trade;
import org.fabulous.fix.FixMessage;

public class TradeMapper implements Serializable {
    private final Map<Integer, SerializableBiConsumer<TradeBuilder, String>> mapping;

    public TradeMapper(Map<Integer, SerializableBiConsumer<TradeBuilder, String>> mapping) {
        this.mapping = mapping;
    }

    public Trade map(FixMessage message) {
        TradeBuilder builder = new TradeBuilder();
        for (Map.Entry<Integer, String> entry : message.getFields().entrySet()) {
            SerializableBiConsumer<TradeBuilder, String> setter = mapping.get(entry.getKey());
            if (setter != null) {
                setter.accept(builder, entry.getValue());
            }
        }
        Trade trade = builder.build();
        trade.setRawFix(message.getRaw());
        return trade;
    }
}
