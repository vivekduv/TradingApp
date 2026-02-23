package org.fabulous.validation.validators;

import java.io.Serializable;
import java.math.BigDecimal;
import org.fabulous.domain.Trade;
import org.fabulous.validation.SerializableFunction;
import org.fabulous.validation.ValidationResult;
import org.fabulous.validation.Validator;

public class DecimalMinValidator implements Validator , Serializable {
    private final String name;
    private final SerializableFunction<Trade, BigDecimal> fieldGetter;
    private final BigDecimal min;

    public DecimalMinValidator(String name, SerializableFunction<Trade, BigDecimal> fieldGetter, BigDecimal min) {
        this.name = name;
        this.fieldGetter = fieldGetter;
        this.min = min;
    }

    @Override
    public ValidationResult validate(Trade trade) {
        BigDecimal value = fieldGetter.apply(trade);
        if (value == null) {
            return ValidationResult.error(name + " missing");
        }
        if (value.compareTo(min) < 0) {
            return ValidationResult.error(name + " below min");
        }
        return ValidationResult.ok();
    }

    @Override
    public String name() {
        return name;
    }
}
