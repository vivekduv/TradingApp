package org.fabulous.fix;

import java.util.HashMap;
import java.util.Map;

public class FixMessage {
    private final Map<Integer, String> fields = new HashMap<>();
    private final String raw;

    public FixMessage(String raw) {
        this.raw = raw;
    }

    public void put(int tag, String value) {
        fields.put(tag, value);
    }

    public String get(int tag) {
        return fields.get(tag);
    }

    public Map<Integer, String> getFields() {
        return fields;
    }

    public String getRaw() {
        return raw;
    }
}
