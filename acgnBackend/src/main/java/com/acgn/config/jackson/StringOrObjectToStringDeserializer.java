package com.acgn.config.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

public class StringOrObjectToStringDeserializer extends JsonDeserializer<String> {
    @Override
    public String deserialize(JsonParser parser, DeserializationContext ctxt) throws IOException {
        JsonToken token = parser.currentToken();
        if (token == JsonToken.VALUE_STRING) {
            return parser.getValueAsString();
        }
        if (token == JsonToken.START_OBJECT) {
            JsonNode node = parser.getCodec().readTree(parser);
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
            JsonNode response = node.get("response");
            if (response != null) {
                if (response.isTextual()) {
                    return response.asText();
                }
                JsonNode responseData = response.get("data");
                if (responseData != null) {
                    if (responseData.isTextual()) {
                        return responseData.asText();
                    }
                    JsonNode responseDataUrl = responseData.get("url");
                    if (responseDataUrl != null && responseDataUrl.isTextual()) {
                        return responseDataUrl.asText();
                    }
                }
            }
            return null;
        }
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }
        return parser.getValueAsString();
    }
}
