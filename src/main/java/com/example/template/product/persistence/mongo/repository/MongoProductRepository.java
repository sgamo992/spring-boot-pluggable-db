package com.example.template.product.persistence.mongo.repository;

import com.example.template.config.DatabaseProfiles;
import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.persistence.mongo.document.ProductDocument;
import com.mongodb.MongoException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * {@link ProductRepository} on MongoDB, active when it is the selected database. It converts between
 * domain and document, and translates the database errors that the port defines; any other error is
 * propagated unchanged.
 */
@RequiredArgsConstructor
@Repository
@Profile(DatabaseProfiles.MONGO)
class MongoProductRepository implements ProductRepository {

    /** Server error raised when two open transactions write the same document or index key. */
    private static final int WRITE_CONFLICT = 112;

    private static final Sort BY_SKU = Sort.by("sku");

    private final ProductMongoRepository repository;

    /**
     * {@inheritDoc}
     *
     * <p>When two transactions overlap, MongoDB rejects the second write with a write conflict before
     * any version or uniqueness check. On an update it means that someone else is changing the product;
     * on an insert, whose id is new, the only key that can be contended is the sku.
     */
    @Override
    public Product save(Product product) {
        try {
            return repository.save(ProductDocument.fromDomain(product)).toDomain();
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentUpdateException(product.id(), e);
        } catch (DataIntegrityViolationException e) {
            var isInsert = product.version() == null;
            if (isSkuViolation(e) || (isInsert && isWriteConflict(e))) {
                throw new DuplicateSkuException(product.sku(), e);
            }
            if (isWriteConflict(e)) {
                throw new ConcurrentUpdateException(product.id(), e);
            }
            throw e;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(ProductDocument::toDomain);
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<Product> searchByName(String fragment, PageQuery page) {
        var result = repository.findByNameContainingIgnoreCase(
                fragment, PageRequest.of(page.page(), page.size(), BY_SKU));
        return new PageResult<>(result.map(ProductDocument::toDomain).getContent(), result.getTotalElements());
    }

    /** {@inheritDoc} */
    @Override
    public boolean deleteById(UUID id) {
        return repository.deleteDocumentById(id) > 0;
    }

    /**
     * Looks for the index name in the message, because the driver does not expose it in any other way.
     */
    private static boolean isSkuViolation(DataIntegrityViolationException e) {
        return e instanceof DuplicateKeyException
                && String.valueOf(e.getMessage()).contains(ProductDocument.SKU_INDEX);
    }

    private static boolean isWriteConflict(DataIntegrityViolationException e) {
        return e.getCause() instanceof MongoException cause && cause.getCode() == WRITE_CONFLICT;
    }
}
