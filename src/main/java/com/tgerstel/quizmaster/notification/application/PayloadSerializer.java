package com.tgerstel.quizmaster.notification.application;

/**
 * Converts event payloads to and from their stored text form.
 */
public interface PayloadSerializer {

    String write(Object payload);

    <T> T read(String payload, Class<T> type);
}
