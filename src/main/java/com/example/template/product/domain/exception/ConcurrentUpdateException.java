package com.example.template.product.domain.exception;

import java.util.UUID;

/**
 * Signals that a product was modified or deleted after the caller read it.
 */
public class ConcurrentUpdateException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param id    identifier of the product that could not be saved
     * @param cause error reported by the database, or {@code null} if there is none
     */
    public ConcurrentUpdateException(UUID id, Throwable cause) {
        super("Product " + id + " was modified or deleted by someone else", cause);
    }
}
