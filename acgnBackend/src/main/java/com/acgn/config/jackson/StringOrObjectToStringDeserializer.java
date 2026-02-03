package com.acgn.config.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

public class StringOrObjectToStringDeserializer extends JsonDeserializer<String> {
    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonToken t = p.currentToken();
        if (t == JsonToken.VALUE_STRING) {
            return p.getValueAsString();
        }
        if (t == JsonToken.START_OBJECT) {
            JsonNode node = p.getCodec().readTree(p);

            JsonNode url = node.get("url");
            if (url != null && url.isTextual()) {
                return url.asText();
            }

            JsonNode data = node.get("data");
            if (data != null) {
                if (data.isTextual()) {
                    return data.asText();
                }
                JsonNode dataUrl = data.get("url");
                if (dataUrl != null && dataUrl.isTextual()) {
                    return dataUrl.asText();
                }
            }

            JsonNode resp = node.get("response");
            if (resp != null) {
                if (resp.isTextual()) {
                    return resp.asText();
                }
                JsonNode respData = resp.get("data");
                if (respData != null) {
                    if (respData.isTextual()) {
                        return respData.asText();
                    }
                    JsonNode respDataUrl = respData.get("url");
                    if (respDataUrl != null && respDataUrl.isTextual()) {
                        return respDataUrl.asText();
                    }
                }
            }

            return null;
        }
        if (t == JsonToken.VALUE_NULL) {
            return null;
        }
        return p.getValueAsString();
    }
}
