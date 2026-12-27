package com.example.template.product.domain.exception;

import java.util.UUID;

/**
 * Signals that the requested product does not exist.
 */
public class ProductNotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param id identifier that was not found
     */
    public ProductNotFoundException(UUID id) {
        super("Product " + id + " does not exist");
    }
}
