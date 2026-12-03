package com.tgerstel.quizmaster.web;

import com.tgerstel.quizmaster.quiz.domain.QuizStateConflictException;
import com.tgerstel.quizmaster.quiz.domain.QuizValidationException;
import com.tgerstel.quizmaster.shared.GoneException;
import com.tgerstel.quizmaster.shared.NotFoundException;
import com.tgerstel.quizmaster.shared.TooManyRequestsException;
import com.tgerstel.quizmaster.survey.domain.SurveyStateConflictException;
import com.tgerstel.quizmaster.survey.domain.SurveyValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Error responses of the new modules as {@code application/problem+json} (RFC 9457, ticket 05).
 *
 * <p>The base class already turns Spring MVC errors into Problem Details: bean validation and unreadable bodies give
 * 400, unsupported methods 405, and so on. 401 and 403 come from the security filter chains instead. Legacy
 * controllers keep their own {@code ErrorController} until ticket 16; this advice runs first for the new packages.
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = {
        "com.tgerstel.quizmaster.quiz",
        "com.tgerstel.quizmaster.survey",
        "com.tgerstel.quizmaster.access",
        "com.tgerstel.quizmaster.notification"})
public class ProblemDetailsAdvice extends ResponseEntityExceptionHandler {

    @ExceptionHandler({QuizValidationException.class, SurveyValidationException.class})
    ResponseEntity<ProblemDetail> validation(RuntimeException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({QuizStateConflictException.class, SurveyStateConflictException.class})
    ResponseEntity<ProblemDetail> conflict(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(GoneException.class)
    ResponseEntity<ProblemDetail> gone(GoneException ex) {
        return problem(HttpStatus.GONE, ex.getMessage());
    }

    @ExceptionHandler(TooManyRequestsException.class)
    ResponseEntity<ProblemDetail> tooManyRequests(TooManyRequestsException ex) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        ex.retryAfter().ifPresent(retryAfter ->
                response.header(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, retryAfter.toSeconds()))));
        return response.body(body);
    }

    /** Anything unexpected: 500 without internal details, which only go to the log. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
