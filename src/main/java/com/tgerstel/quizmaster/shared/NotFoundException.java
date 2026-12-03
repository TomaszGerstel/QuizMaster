package com.tgerstel.quizmaster.shared;

/** The requested resource does not exist, or is not visible to the caller (e.g. a Draft on a Public Link). 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
