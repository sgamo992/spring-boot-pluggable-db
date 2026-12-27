package com.example.template.product.persistence.jpa.entity;

import com.example.template.product.domain.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * Row of the {@code products} table. It is public only for the repositories of the JPA adapter and
 * must not be used outside of it: callers of the adapter only see {@link Product}.
 *
 * <p>The id is assigned by the application, so it is the {@code null} version that tells Spring Data
 * that the row has to be inserted.
 *
 * <p>The constructor without arguments is required by JPA. The order of the fields is the order of the
 * parameters of the other one.
 */
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false, length = 40)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;

    /**
     * Converts a domain product to a detached entity.
     *
     * @param product product to convert
     * @return the corresponding entity
     */
    public static ProductEntity fromDomain(Product product) {
        return new ProductEntity(product.id(), product.sku(), product.name(), product.price(),
                product.createdAt(), product.version());
    }

    /**
     * Converts this entity to a domain product.
     *
     * @return the corresponding product
     */
    public Product toDomain() {
        return new Product(id, sku, name, price, createdAt, version);
    }
}
