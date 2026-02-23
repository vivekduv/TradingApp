package org.fabulous.fix;

import java.util.regex.Pattern;

public class FixParser {
    private final char delimiter;

    public FixParser(String delimiter) {
        if (delimiter == null || delimiter.isEmpty()) {
            this.delimiter = '\u0001';
        } else if ("SOH".equalsIgnoreCase(delimiter)) {
            this.delimiter = '\u0001';
        } else
         if ("|".equalsIgnoreCase(delimiter)) {
            this.delimiter = '|';
        } else {
            this.delimiter = delimiter.charAt(0);
        }
    }

    public FixMessage parse(String raw) {
        FixMessage message = new FixMessage(raw);
        if (raw == null || raw.isEmpty()) {
            return message;
        }
        String[] parts = raw.split(Pattern.quote(String.valueOf(delimiter)));
        for (String part : parts) {
            int idx = part.indexOf('=');
            if (idx <= 0 || idx == part.length() - 1) {
                continue;
            }
            String tagStr = part.substring(0, idx);
            String value = part.substring(idx + 1);
            try {
                int tag = Integer.parseInt(tagStr);
                message.put(tag, value);
            } catch (NumberFormatException ignored) {
                // Skip invalid tags
            }
        }
        return message;
    }
}
