package com.example.template.product.domain;

import java.util.List;

/**
 * Page of results returned by a repository.
 *
 * @param items items of the page, empty if the page is past the end
 * @param total number of items matching the search across all pages
 * @param <T>   type of the items
 */
public record PageResult<T>(List<T> items, long total) {

    /**
     * Copies the items, so the page is immutable.
     */
    public PageResult {
        items = List.copyOf(items);
    }
}
