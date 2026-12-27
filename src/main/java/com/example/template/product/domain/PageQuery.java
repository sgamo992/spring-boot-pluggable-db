package com.example.template.product.domain;

/**
 * Page requested from a repository.
 *
 * @param page zero-based page index
 * @param size maximum number of items in the page
 */
public record PageQuery(int page, int size) {

    /**
     * Validates the components.
     *
     * @throws IllegalArgumentException if {@code page} is negative or {@code size} is less than 1
     */
    public PageQuery {
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative: " + page);
        }
        if (size < 1) {
            throw new IllegalArgumentException("size must be at least 1: " + size);
        }
    }
}
