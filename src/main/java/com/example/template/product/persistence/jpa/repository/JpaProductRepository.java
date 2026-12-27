package com.example.template.product.persistence.jpa.repository;

import com.example.template.config.DatabaseProfiles;
import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.persistence.jpa.entity.ProductEntity;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * {@link ProductRepository} on a relational database, active when PostgreSQL is selected. It converts
 * between domain and entity, and translates the database errors that the port defines; any other error
 * is propagated unchanged.
 */
@RequiredArgsConstructor
@Repository
@Profile(DatabaseProfiles.POSTGRES)
class JpaProductRepository implements ProductRepository {

    private static final String SKU_CONSTRAINT = "uk_products_sku";
    private static final Sort BY_SKU = Sort.by("sku");

    private final ProductJpaRepository repository;

    /**
     * {@inheritDoc}
     *
     * <p>The flush makes violations and the new version emerge here, instead of at the commit of a
     * surrounding transaction, where they could no longer be translated.
     */
    @Override
    public Product save(Product product) {
        try {
            return repository.saveAndFlush(ProductEntity.fromDomain(product)).toDomain();
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentUpdateException(product.id(), e);
        } catch (DataIntegrityViolationException e) {
            if (isSkuViolation(e)) {
                throw new DuplicateSkuException(product.sku(), e);
            }
            throw e;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(ProductEntity::toDomain);
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<Product> searchByName(String fragment, PageQuery page) {
        var result = repository.findByNameContainingIgnoreCase(
                fragment, PageRequest.of(page.page(), page.size(), BY_SKU));
        return new PageResult<>(result.map(ProductEntity::toDomain).getContent(), result.getTotalElements());
    }

    /** {@inheritDoc} */
    @Override
    public boolean deleteById(UUID id) {
        return repository.deleteRowById(id) > 0;
    }

    private static boolean isSkuViolation(DataIntegrityViolationException e) {
        return e.getCause() instanceof ConstraintViolationException violation
                && SKU_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName());
    }
}
