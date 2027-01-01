package io.github.leosoaresa.elysium.model.catalog;

/** A circuit cannot show its ports because one of its pins is invalid. */
public class InvalidInterfaceException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    InvalidInterfaceException(String message, IllegalArgumentException cause) {
        super(message, cause);
    }
}
