package org.fabulous.flink;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.flink.api.common.serialization.DeserializationSchema;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.api.common.typeinfo.Types;

/**
 * Defensive string deserializer that tolerates tombstones or empty payloads.
 */
public class SafeStringSchema implements DeserializationSchema<String> {
    @Override
    public String deserialize(byte[] message) throws IOException {
        if (message == null || message.length == 0) {
            return null;
        }
        return new String(message, StandardCharsets.UTF_8);
    }

    @Override
    public boolean isEndOfStream(String nextElement) {
        return false;
    }

    @Override
    public TypeInformation<String> getProducedType() {
        return Types.STRING;
    }
}
