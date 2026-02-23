package org.fabulous.validation;

import java.io.Serializable;
import org.fabulous.domain.Trade;

public interface Validator extends Serializable {
    ValidationResult validate(Trade trade);
    String name();
}
