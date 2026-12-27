package com.example.template.product.application;

import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.domain.exception.ProductNotFoundException;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use cases on products. It depends only on the persistence port, so it is the same for every
 * database.
 *
 * <p>Persistence exceptions are left to propagate: after one of them the transaction can no longer be
 * used. In particular a duplicated sku is not checked in advance, because with concurrent requests
 * only the database constraint is reliable.
 */
@RequiredArgsConstructor
@Service
public class ProductService {

    private final ProductRepository repository;

    /**
     * Creates a product.
     *
     * @param sku   unique code
     * @param name  descriptive name
     * @param price price with at most 2 decimals
     * @return the stored product
     * @throws IllegalArgumentException if sku or price are not valid, see {@link Product}
     * @throws DuplicateSkuException    if another product has the same sku
     */
    @Transactional
    public Product create(String sku, String name, BigDecimal price) {
        return repository.save(Product.create(sku, name, price));
    }

    /**
     * Returns a product.
     *
     * @param id identifier of the product
     * @return the product
     * @throws ProductNotFoundException if it does not exist
     */
    @Transactional(readOnly = true)
    public Product get(UUID id) {
        return find(id);
    }

    /**
     * Searches products by name, ignoring case.
     *
     * @param nameFragment text contained in the name; if empty, every product matches
     * @param page         page to return
     * @return the requested page, ordered by sku
     */
    @Transactional(readOnly = true)
    public PageResult<Product> search(String nameFragment, PageQuery page) {
        return repository.searchByName(nameFragment, page);
    }

    /**
     * Changes the details of a product, provided that nobody changed it after the caller read it.
     *
     * @param id      identifier of the product
     * @param name    new name
     * @param price   new price with at most 2 decimals
     * @param version version the caller read, on which the change is based
     * @return the stored product, with its new version
     * @throws ProductNotFoundException  if the product does not exist
     * @throws ConcurrentUpdateException if {@code version} is outdated
     * @throws IllegalArgumentException  if the price is not valid, see {@link Product}
     */
    @Transactional
    public Product update(UUID id, String name, BigDecimal price, long version) {
        var stored = find(id);
        // The version is the caller's, not the stored one: it is what reveals an outdated change
        return repository.save(new Product(stored.id(), stored.sku(), name, price, stored.createdAt(), version));
    }

    /**
     * Deletes a product.
     *
     * @param id identifier of the product
     * @throws ProductNotFoundException if it does not exist
     */
    @Transactional
    public void delete(UUID id) {
        if (!repository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
    }

    private Product find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
