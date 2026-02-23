package org.fabulous.mapping;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import org.fabulous.config.AppProperties;

public class TradeMappingRegistry implements Serializable {
    private final AppProperties.MappingProperties mappingProperties;

    public TradeMappingRegistry(AppProperties.MappingProperties mappingProperties) {
        this.mappingProperties = mappingProperties;
    }

    public TradeMapper build() {
        Map<Integer, SerializableBiConsumer<TradeBuilder, String>> compiled = new HashMap<>();
        for (AppProperties.MappingProperties.FieldMapping field : mappingProperties.getFields()) {
            SerializableBiConsumer<TradeBuilder, String> setter = resolveSetter(field.getField());
            if (setter != null) {
                compiled.put(field.getTag(), setter);
            }
        }
        return new TradeMapper(compiled);
    }

    private SerializableBiConsumer<TradeBuilder, String> resolveSetter(String fieldName) {
        if (fieldName == null) {
            return null;
        }
        return switch (fieldName) {
            case "execId" -> TradeBuilder::execId;
            case "clOrdId" -> TradeBuilder::clOrdId;
            case "origClOrdId" -> TradeBuilder::origClOrdId;
            case "symbol" -> TradeBuilder::symbol;
            case "tradeDate" -> TradeBuilder::tradeDate;
            case "settleDate" -> TradeBuilder::settleDate;
            case "price" -> TradeBuilder::price;
            case "quantity" -> TradeBuilder::quantity;
            case "execType" -> TradeBuilder::execType;
            default -> null;
        };
    }
}
