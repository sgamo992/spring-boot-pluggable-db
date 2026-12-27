package com.example.template.product.persistence.mongo.document;

import com.example.template.product.domain.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Document of the {@code products} collection. It is public only for the repositories of the MongoDB
 * adapter and must not be used outside of it: callers of the adapter only see {@link Product}.
 *
 * <p>The id is assigned by the application, so it is the {@code null} version that tells Spring Data
 * that the document has to be inserted.
 *
 * @param id        identifier, stored as a standard UUID
 * @param sku       unique code
 * @param name      descriptive name
 * @param price     price, stored as {@code Decimal128}
 * @param createdAt creation instant
 * @param version   version used for optimistic locking
 */
@Document("products")
public record ProductDocument(
        @Id UUID id,
        @Indexed(unique = true, name = ProductDocument.SKU_INDEX) String sku,
        String name,
        BigDecimal price,
        Instant createdAt,
        @Version Long version) {

    /** Name of the unique index on {@code sku}. */
    public static final String SKU_INDEX = "uk_products_sku";

    /**
     * Converts a domain product to a document.
     *
     * @param product product to convert
     * @return the corresponding document
     */
    public static ProductDocument fromDomain(Product product) {
        return new ProductDocument(product.id(), product.sku(), product.name(), product.price(),
                product.createdAt(), product.version());
    }

    /**
     * Converts this document to a domain product.
     *
     * @return the corresponding product
     */
    public Product toDomain() {
        return new Product(id, sku, name, price, createdAt, version);
    }
}
