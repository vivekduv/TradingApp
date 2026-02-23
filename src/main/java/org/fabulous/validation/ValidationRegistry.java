package org.fabulous.validation;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.fabulous.config.AppProperties;
import org.fabulous.domain.Trade;
import org.fabulous.validation.SerializableFunction;
import org.fabulous.validation.validators.DateFormatValidator;
import org.fabulous.validation.validators.DecimalMinValidator;

public class ValidationRegistry implements Serializable {
    private final AppProperties.ValidationProperties properties;

    public ValidationRegistry(AppProperties.ValidationProperties properties) {
        this.properties = properties;
    }

    public List<Validator> build() {
        List<Validator> validators = new ArrayList<>();
        for (AppProperties.ValidationProperties.ValidatorConfig config : properties.getValidators()) {
            Validator validator = buildValidator(config);
            if (validator != null) {
                validators.add(validator);
            }
        }
        return validators;
    }

    private Validator buildValidator(AppProperties.ValidationProperties.ValidatorConfig config) {
        if (config.getName() == null || config.getField() == null) {
            return null;
        }
        return switch (config.getName()) {
            case "tradeDate" -> new DateFormatValidator(
                "tradeDate",
                Trade::getTradeDate,
                config.getFormat()
            );
            case "settleDate" -> new DateFormatValidator(
                "settleDate",
                Trade::getSettleDate,
                config.getFormat()
            );
            case "price" -> new DecimalMinValidator(
                "price",
                Trade::getPrice,
                BigDecimal.valueOf(config.getMin() == null ? 0 : config.getMin())
            );
            case "quantity" -> new DecimalMinValidator(
                "quantity",
                Trade::getQuantity,
                BigDecimal.valueOf(config.getMin() == null ? 0 : config.getMin())
            );
            case "dateFormat" -> new DateFormatValidator(
                config.getField(),
                resolveStringField(config.getField()),
                config.getFormat()
            );
            case "decimalMin" -> new DecimalMinValidator(
                config.getField(),
                resolveDecimalField(config.getField()),
                BigDecimal.valueOf(config.getMin() == null ? 0 : config.getMin())
            );
            default -> null;
        };
    }

    private SerializableFunction<Trade, String> resolveStringField(String field) {
        return switch (field) {
            case "tradeDate" -> Trade::getTradeDate;
            case "settleDate" -> Trade::getSettleDate;
            case "symbol" -> Trade::getSymbol;
            default -> trade -> null;
        };
    }

    private SerializableFunction<Trade, java.math.BigDecimal> resolveDecimalField(String field) {
        return switch (field) {
            case "price" -> Trade::getPrice;
            case "quantity" -> Trade::getQuantity;
            default -> trade -> null;
        };
    }
}
