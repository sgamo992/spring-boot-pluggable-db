package com.example.template.product.persistence.mongo.repository;

import com.example.template.product.persistence.mongo.document.ProductDocument;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data access to the {@code products} collection, used only by {@link MongoProductRepository}.
 */
interface ProductMongoRepository extends MongoRepository<ProductDocument, UUID> {

    /**
     * Finds the documents whose name contains a fragment, ignoring case. Spring Data quotes the
     * regular expression symbols contained in the fragment.
     *
     * @param fragment text to look for
     * @param pageable page and ordering
     * @return the requested page
     */
    Page<ProductDocument> findByNameContainingIgnoreCase(String fragment, Pageable pageable);

    /**
     * Deletes a document, whatever its version.
     *
     * @param id identifier of the document
     * @return number of deleted documents, 0 or 1
     */
    long deleteDocumentById(UUID id);
}
