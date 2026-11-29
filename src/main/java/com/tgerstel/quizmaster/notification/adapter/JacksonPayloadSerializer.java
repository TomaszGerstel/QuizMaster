package com.tgerstel.quizmaster.notification.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tgerstel.quizmaster.notification.application.PayloadSerializer;

/**
 * JSON payloads using the application's {@link ObjectMapper}.
 */
class JacksonPayloadSerializer implements PayloadSerializer {

    private final ObjectMapper mapper;

    JacksonPayloadSerializer(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String write(Object payload) {
        try {
            return mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot serialise event payload " + payload.getClass().getName(), e);
        }
    }

    @Override
    public <T> T read(String payload, Class<T> type) {
        try {
            return mapper.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot read event payload as " + type.getName(), e);
        }
    }
}
