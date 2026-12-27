package com.example.template.product.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Behaviour that every {@link ProductRepository} must have. Each implementation is tested by a
 * subclass that provides the repository and a way to empty its storage.
 *
 * <p>Subclasses must not be transactional: a test rolled back at the end never commits, and would
 * hide the violations that a database reports only at commit time.
 */
public abstract class ProductRepositoryContract {

    /** Has nanoseconds, so a round trip also proves that no precision is lost by the storage. */
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00.123456789Z");

    private static final PageQuery FIRST_PAGE = new PageQuery(0, 20);

    /**
     * Provides the implementation under test.
     *
     * @return the repository, working on the storage emptied by {@link #clearStorage()}
     */
    protected abstract ProductRepository repository();

    /**
     * Removes every product from the storage. Runs before each test.
     */
    protected abstract void clearStorage();

    @BeforeEach
    void startFromEmptyStorage() {
        clearStorage();
    }

    @Test
    void savedProductIsReadBackEqual() {
        var product = product("SKU-1", "Desk lamp");

        var saved = repository().save(product);

        assertThat(saved.version()).isNotNull();
        assertThat(saved).usingRecursiveComparison().ignoringFields("version").isEqualTo(product);
        assertThat(repository().findById(product.id())).contains(saved);
    }

    @Test
    void unknownIdIsNotFound() {
        assertThat(repository().findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void updateStoresDetailsAndChangesVersion() {
        var saved = repository().save(product("SKU-1", "Desk lamp"));

        var updated = repository().save(saved.withDetails("Floor lamp", new BigDecimal("25.50")));

        assertThat(updated.name()).isEqualTo("Floor lamp");
        assertThat(updated.price()).isEqualTo(new BigDecimal("25.50"));
        assertThat(updated.version()).isNotNull().isNotEqualTo(saved.version());
        assertThat(repository().findById(saved.id())).contains(updated);
    }

    @Test
    void updateWithOutdatedVersionIsRejected() {
        var saved = repository().save(product("SKU-1", "Desk lamp"));
        var updated = repository().save(saved.withDetails("First change", saved.price()));
        var outdated = saved.withDetails("Second change", saved.price());

        assertThatExceptionOfType(ConcurrentUpdateException.class)
                .isThrownBy(() -> repository().save(outdated));

        assertThat(repository().findById(saved.id())).contains(updated);
    }

    @Test
    void updateOfDeletedProductIsRejected() {
        var saved = repository().save(product("SKU-1", "Desk lamp"));
        repository().deleteById(saved.id());
        var changed = saved.withDetails("Floor lamp", saved.price());

        assertThatExceptionOfType(ConcurrentUpdateException.class)
                .isThrownBy(() -> repository().save(changed));

        assertThat(repository().findById(saved.id())).isEmpty();
    }

    @Test
    void duplicateSkuIsRejected() {
        var first = repository().save(product("SKU-1", "Desk lamp"));
        var second = product("SKU-1", "Floor lamp");

        assertThatExceptionOfType(DuplicateSkuException.class)
                .isThrownBy(() -> repository().save(second))
                .withMessageContaining("SKU-1");

        assertThat(repository().findById(first.id())).contains(first);
        assertThat(repository().findById(second.id())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"lamp", "LAMP", "sk la", "Desk Lamp"})
    void searchIsPartialAndIgnoresCase(String fragment) {
        var lamp = repository().save(product("SKU-1", "Desk Lamp"));
        repository().save(product("SKU-2", "Chair"));

        var result = repository().searchByName(fragment, FIRST_PAGE);

        assertThat(result.items()).containsExactly(lamp);
        assertThat(result.total()).isEqualTo(1);
    }

    @Test
    void searchWithEmptyFragmentMatchesEverything() {
        saveAll("SKU-1", "SKU-2");

        assertThat(repository().searchByName("", FIRST_PAGE).total()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"%, 100% cotton", "_, snake_case", "., v1.5", "*, 5* hotel"})
    void searchTreatsSpecialCharactersLiterally(String symbol, String matchingName) {
        var matching = repository().save(product("SKU-1", matchingName));
        repository().save(product("SKU-2", "Plain name"));

        var result = repository().searchByName(symbol, FIRST_PAGE);

        assertThat(result.items()).containsExactly(matching);
        assertThat(result.total()).isEqualTo(1);
    }

    @Test
    void pagesAreOrderedBySku() {
        // '-' precedes digits and digits precede letters: linguistic collations order them differently
        saveAll("B", "A1", "AB", "A-2", "A");

        assertThat(skusOfPage(0)).containsExactly("A", "A-2");
        assertThat(skusOfPage(1)).containsExactly("A1", "AB");
        assertThat(skusOfPage(2)).containsExactly("B");
    }

    @Test
    void totalCountsEveryMatchOnAnyPage() {
        saveAll("SKU-1", "SKU-2", "SKU-3");
        repository().save(product("SKU-4", "Chair"));

        assertThat(repository().searchByName("lamp", new PageQuery(0, 2)).total()).isEqualTo(3);
        assertThat(repository().searchByName("lamp", new PageQuery(1, 2)).total()).isEqualTo(3);
    }

    @Test
    void pagePastTheEndIsEmpty() {
        saveAll("SKU-1", "SKU-2", "SKU-3");

        var result = repository().searchByName("lamp", new PageQuery(5, 2));

        assertThat(result.items()).isEmpty();
        assertThat(result.total()).isEqualTo(3);
    }

    @Test
    void deleteReportsWhetherTheProductExisted() {
        var saved = repository().save(product("SKU-1", "Desk lamp"));

        assertThat(repository().deleteById(saved.id())).isTrue();
        assertThat(repository().findById(saved.id())).isEmpty();
        assertThat(repository().deleteById(saved.id())).isFalse();
    }

    private void saveAll(String... skus) {
        Stream.of(skus).map(sku -> product(sku, "Lamp " + sku)).forEach(repository()::save);
    }

    private Stream<String> skusOfPage(int page) {
        return repository().searchByName("lamp", new PageQuery(page, 2)).items().stream().map(Product::sku);
    }

    private static Product product(String sku, String name) {
        return new Product(UUID.randomUUID(), sku, name, new BigDecimal("19.90"), CREATED_AT, null);
    }
}
