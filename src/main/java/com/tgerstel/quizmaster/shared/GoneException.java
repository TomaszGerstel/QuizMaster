package com.tgerstel.quizmaster.shared;

/** The resource existed but is no longer available, e.g. a Closed Quiz or a used one-time token. 410. */
public class GoneException extends RuntimeException {

    public GoneException(String message) {
        super(message);
    }
}
