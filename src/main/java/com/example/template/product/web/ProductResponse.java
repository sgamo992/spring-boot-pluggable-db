package com.example.template.product.web;

import com.example.template.product.domain.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Product returned by the API.
 *
 * @param id        identifier
 * @param sku       unique code
 * @param name      descriptive name
 * @param price     price with 2 decimals
 * @param createdAt creation instant
 * @param version   version to send back when changing the product
 */
public record ProductResponse(
        UUID id, String sku, String name, BigDecimal price, Instant createdAt, long version) {

    /**
     * Converts a stored product.
     *
     * @param product product returned by the service, with a version
     * @return the corresponding response
     */
    static ProductResponse from(Product product) {
        return new ProductResponse(product.id(), product.sku(), product.name(), product.price(),
                product.createdAt(), product.version());
    }
}
