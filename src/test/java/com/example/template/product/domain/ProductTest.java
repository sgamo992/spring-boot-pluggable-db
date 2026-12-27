package com.example.template.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Verifies the rules that {@link Product} enforces to behave the same on every database.
 */
class ProductTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00.123456789Z");

    @Test
    void createGeneratesDistinctIdsAndNoVersion() {
        var first = product("SKU-1", "10.00");
        var second = product("SKU-1", "10.00");

        assertThat(first.id()).isNotNull().isNotEqualTo(second.id());
        assertThat(first.version()).isNull();
    }

    @Test
    void createdAtIsTruncatedToMilliseconds() {
        var product = new Product(UUID.randomUUID(), "SKU-1", "Product", BigDecimal.TEN, CREATED_AT, null);

        assertThat(product.createdAt()).isEqualTo(Instant.parse("2026-01-15T10:30:00.123Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10", "10.0", "10.00", "10.000", "1E+1"})
    void priceAlwaysHasTwoDecimals(String price) {
        // isEqualTo relies on equals, which also compares the scale
        assertThat(product("SKU-1", price).price()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void priceThatWouldNeedRoundingIsRejected() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> product("SKU-1", "10.001"))
                .withMessageContaining("price")
                .withMessageContaining("10.001");
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "0", "-", "ABC-123", "ABCDEFGHIJKLMNOPQRSTUVWXYZ-0123456789-AB"})
    void validSkuIsAccepted(String sku) {
        assertThat(product(sku, "10.00").sku()).isEqualTo(sku);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "abc", "SKU_1", "SKU 1", "CAFFÈ", "SKU-1\n",
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ-0123456789-ABC"})
    void invalidSkuIsRejected(String sku) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> product(sku, "10.00"))
                .withMessageContaining("sku");
    }

    @Test
    void withDetailsChangesOnlyNameAndPrice() {
        var original = new Product(UUID.randomUUID(), "SKU-1", "Old", new BigDecimal("10.00"), CREATED_AT, 3L);

        var changed = original.withDetails("New", new BigDecimal("12.5"));

        assertThat(changed).isEqualTo(new Product(
                original.id(), "SKU-1", "New", new BigDecimal("12.50"), original.createdAt(), 3L));
        assertThat(original.name()).isEqualTo("Old");
    }

    private static Product product(String sku, String price) {
        return Product.create(sku, "Product", new BigDecimal(price));
    }
}
