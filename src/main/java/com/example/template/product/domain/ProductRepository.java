package com.example.template.product.domain;

import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for products. Every supported database provides an implementation, and all of
 * them behave as described here.
 *
 * <p><b>Version.</b> {@link Product#version()} is {@code null} until the first save and is then
 * assigned by the implementation. Callers treat it as an opaque value: it changes whenever the
 * stored data changes, but its absolute value and increment are not defined.
 */
public interface ProductRepository {

    /**
     * Inserts a product whose version is {@code null}, or updates the stored one otherwise. An update
     * succeeds only if the given version is the stored one.
     *
     * @param product product to store
     * @return the stored product, with its new version; use it for any further change
     * @throws DuplicateSkuException     if another product has the same sku
     * @throws ConcurrentUpdateException if the version is outdated or the product has been deleted
     */
    Product save(Product product);

    /**
     * Finds a product by id.
     *
     * @param id identifier to look for
     * @return the product, or empty if it does not exist
     */
    Optional<Product> findById(UUID id);

    /**
     * Finds the products whose name contains a fragment, ignoring case. Every character of the
     * fragment is literal: wildcards and regular expression symbols have no special meaning. An
     * empty fragment matches every product.
     *
     * @param fragment text to look for in the name
     * @param page     page to return
     * @return the requested page ordered by ascending sku, comparing character codes; it has no items
     *         if it is past the end, while its total still counts every match
     */
    PageResult<Product> searchByName(String fragment, PageQuery page);

    /**
     * Deletes a product, whatever its version.
     *
     * @param id identifier of the product to delete
     * @return {@code true} if the product existed, {@code false} otherwise
     */
    boolean deleteById(UUID id);
}
