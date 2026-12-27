package com.example.template.product.persistence;

import com.example.template.product.domain.ProductRepository;

/**
 * Runs the contract on {@link InMemoryProductRepository}, which also validates the contract itself
 * without a database.
 */
class InMemoryProductRepositoryTest extends ProductRepositoryContract {

    private final InMemoryProductRepository repository = new InMemoryProductRepository();

    @Override
    protected ProductRepository repository() {
        return repository;
    }

    @Override
    protected void clearStorage() {
        repository.clear();
    }
}
