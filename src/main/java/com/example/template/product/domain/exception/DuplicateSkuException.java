package com.example.template.product.domain.exception;

/**
 * Signals that a product cannot be saved because another one already has the same sku.
 */
public class DuplicateSkuException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param sku   duplicated sku
     * @param cause error reported by the database, or {@code null} if there is none
     */
    public DuplicateSkuException(String sku, Throwable cause) {
        super("A product with sku '" + sku + "' already exists", cause);
    }
}
