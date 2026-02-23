package org.fabulous.mapping;

import java.io.Serializable;
import java.math.BigDecimal;
import org.fabulous.domain.Trade;

public class TradeBuilder implements Serializable {
    private final Trade trade = new Trade();

    public TradeBuilder execId(String value) {
        trade.setExecId(value);
        return this;
    }

    public TradeBuilder clOrdId(String value) {
        trade.setClOrdId(value);
        return this;
    }

    public TradeBuilder origClOrdId(String value) {
        trade.setOrigClOrdId(value);
        return this;
    }

    public TradeBuilder symbol(String value) {
        trade.setSymbol(value);
        return this;
    }

    public TradeBuilder tradeDate(String value) {
        trade.setTradeDate(value);
        return this;
    }

    public TradeBuilder settleDate(String value) {
        trade.setSettleDate(value);
        return this;
    }

    public TradeBuilder price(String value) {
        trade.setPrice(parseDecimal(value));
        return this;
    }

    public TradeBuilder quantity(String value) {
        trade.setQuantity(parseDecimal(value));
        return this;
    }

    public TradeBuilder execType(String value) {
        trade.setExecType(value);
        return this;
    }

    public Trade build() {
        return trade;
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }
}
