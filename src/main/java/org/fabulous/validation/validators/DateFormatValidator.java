package org.fabulous.validation.validators;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import org.fabulous.domain.Trade;
import org.fabulous.validation.SerializableFunction;
import org.fabulous.validation.ValidationResult;
import org.fabulous.validation.Validator;

public class DateFormatValidator implements Validator , Serializable {
    private final String name;
    private final SerializableFunction<Trade, String> fieldGetter;
    private final String pattern;
    private transient DateTimeFormatter formatter;

    public DateFormatValidator(String name, SerializableFunction<Trade, String> fieldGetter, String format) {
        this.name = name;
        this.fieldGetter = fieldGetter;
        this.pattern = format;
        this.formatter = DateTimeFormatter.ofPattern(format);
    }

    @Override
    public ValidationResult validate(Trade trade) {
        String value = fieldGetter.apply(trade);
        if (value == null || value.isBlank()) {
            return ValidationResult.error(name + " missing");
        }
        try {
            DateTimeFormatter fmt = formatter;
            if (fmt == null) {
                fmt = DateTimeFormatter.ofPattern(pattern);
                formatter = fmt;
            }
            LocalDate.parse(value, fmt);
            return ValidationResult.ok();
        } catch (DateTimeParseException ex) {
            return ValidationResult.error(name + " invalid: " + value);
        }
    }

    @Override
    public String name() {
        return name;
    }
}
