package com.example.template.product.persistence.jpa.repository;

import com.example.template.product.persistence.jpa.entity.ProductEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data access to the {@code products} table, used only by {@link JpaProductRepository}.
 */
interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    /**
     * Finds the rows whose name contains a fragment, ignoring case. Spring Data escapes the
     * {@code LIKE} wildcards contained in the fragment.
     *
     * @param fragment text to look for
     * @param pageable page and ordering
     * @return the requested page
     */
    Page<ProductEntity> findByNameContainingIgnoreCase(String fragment, Pageable pageable);

    /**
     * Deletes a row with a single statement, whatever its version. The persistence context is flushed
     * before and cleared after, because the statement bypasses it.
     *
     * @param id identifier of the row
     * @return number of deleted rows, 0 or 1
     */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ProductEntity p where p.id = :id")
    int deleteRowById(UUID id);
}
