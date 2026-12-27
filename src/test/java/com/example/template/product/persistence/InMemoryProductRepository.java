package com.example.template.product.persistence;

import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * {@link ProductRepository} backed by a map, for tests that need no database. It is not thread safe.
 */
public class InMemoryProductRepository implements ProductRepository {

    private final Map<UUID, Product> products = new HashMap<>();

    /**
     * {@inheritDoc}
     *
     * <p>A single comparison covers insert, outdated version and deleted product, because a missing
     * product counts as having a {@code null} version.
     */
    @Override
    public Product save(Product product) {
        var storedVersion = findById(product.id()).map(Product::version).orElse(null);
        if (!Objects.equals(storedVersion, product.version())) {
            throw new ConcurrentUpdateException(product.id(), null);
        }
        if (isSkuUsedByAnother(product)) {
            throw new DuplicateSkuException(product.sku(), null);
        }
        var saved = withNextVersion(product);
        products.put(saved.id(), saved);
        return saved;
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Product> findById(UUID id) {
        return Optional.ofNullable(products.get(id));
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<Product> searchByName(String fragment, PageQuery page) {
        var lowerCaseFragment = fragment.toLowerCase(Locale.ROOT);
        var matches = products.values().stream()
                .filter(product -> product.name().toLowerCase(Locale.ROOT).contains(lowerCaseFragment))
                .sorted(Comparator.comparing(Product::sku))
                .toList();
        var items = matches.stream()
                .skip((long) page.page() * page.size())
                .limit(page.size())
                .toList();
        return new PageResult<>(items, matches.size());
    }

    /** {@inheritDoc} */
    @Override
    public boolean deleteById(UUID id) {
        return products.remove(id) != null;
    }

    /**
     * Removes every product.
     */
    public void clear() {
        products.clear();
    }

    private boolean isSkuUsedByAnother(Product product) {
        return products.values().stream()
                .anyMatch(other -> other.sku().equals(product.sku()) && !other.id().equals(product.id()));
    }

    private static Product withNextVersion(Product product) {
        var next = product.version() == null ? 0L : product.version() + 1;
        return new Product(
                product.id(), product.sku(), product.name(), product.price(), product.createdAt(), next);
    }
}
