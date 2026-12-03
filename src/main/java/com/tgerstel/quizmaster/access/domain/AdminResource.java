package com.tgerstel.quizmaster.access.domain;

/**
 * Content an Admin Link grants Author access to (ADR-0004). Each value is served by one module's
 * {@code AdminTokenVerifier}; the access module itself knows nothing about Quizzes or Surveys beyond this name.
 */
public enum AdminResource {
    QUIZ,
    SURVEY
}
