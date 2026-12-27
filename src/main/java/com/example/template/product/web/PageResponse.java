package com.example.template.product.web;

import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import java.util.List;
import java.util.function.Function;

/**
 * Page of results returned by the API.
 *
 * @param items items of the page
 * @param page  zero-based page index
 * @param size  requested page size
 * @param total number of matching items across all pages
 * @param <T>   type of the items
 */
public record PageResponse<T>(List<T> items, int page, int size, long total) {

    /**
     * Converts a page returned by the service.
     *
     * @param result page of domain objects
     * @param query  page that was requested
     * @param mapper conversion of a single item
     * @param <S>    type of the domain objects
     * @param <T>    type of the items of the response
     * @return the corresponding response
     */
    static <S, T> PageResponse<T> from(PageResult<S> result, PageQuery query, Function<S, T> mapper) {
        return new PageResponse<>(
                result.items().stream().map(mapper).toList(), query.page(), query.size(), result.total());
    }
}
