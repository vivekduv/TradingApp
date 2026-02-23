package org.fabulous.aggregation;

import java.math.BigDecimal;

public class AggregationResult {
    private String symbol;
    private String tradeDate;
    private String settleDate;
    private BigDecimal sumQuantity;
    private BigDecimal averagePrice;

    public AggregationResult(String symbol, String tradeDate, String settleDate, BigDecimal sumQuantity, BigDecimal averagePrice) {
        this.symbol = symbol;
        this.tradeDate = tradeDate;
        this.settleDate = settleDate;
        this.sumQuantity = sumQuantity;
        this.averagePrice = averagePrice;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getTradeDate() {
        return tradeDate;
    }

    public String getSettleDate() {
        return settleDate;
    }

    public BigDecimal getSumQuantity() {
        return sumQuantity;
    }

    public BigDecimal getAveragePrice() {
        return averagePrice;
    }
}
