package com.example.template.product.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.example.template.config.DatabaseProfiles;
import com.example.template.product.application.ProductService;
import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.PageResult;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.domain.exception.ProductNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Verifies the HTTP contract of {@link ProductController} and the error responses of
 * {@link ApiExceptionHandler}. The database profile is only needed to start the context: no
 * connection is opened.
 */
@WebMvcTest(ProductController.class)
@ActiveProfiles(DatabaseProfiles.POSTGRES)
class ProductControllerTest {

    private static final UUID ID = UUID.fromString("6f1c2a52-6d0e-4a53-9f0b-0f6f1d6c1a11");
    private static final BigDecimal PRICE = new BigDecimal("19.90");
    private static final Product PRODUCT =
            new Product(ID, "SKU-1", "Desk lamp", PRICE, Instant.parse("2026-01-15T10:30:00Z"), 3L);
    private static final String PRODUCT_JSON = """
            {"id": "6f1c2a52-6d0e-4a53-9f0b-0f6f1d6c1a11", "sku": "SKU-1", "name": "Desk lamp",
             "price": 19.90, "createdAt": "2026-01-15T10:30:00Z", "version": 3}""";
    private static final String CREATE_BODY = """
            {"sku": "SKU-1", "name": "Desk lamp", "price": 19.90}""";
    private static final String UPDATE_BODY = """
            {"name": "Desk lamp", "price": 19.90, "version": 3}""";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ProductService service;

    @Test
    void createReturns201WithLocation() {
        given(service.create("SKU-1", "Desk lamp", PRICE)).willReturn(PRODUCT);

        var result = post(CREATE_BODY);

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "http://localhost/api/products/" + ID)
                .bodyJson().isStrictlyEqualTo(PRODUCT_JSON);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            sku   | {"name": "Desk lamp", "price": 19.90}
            sku   | {"sku": "sku 1", "name": "Desk lamp", "price": 19.90}
            name  | {"sku": "SKU-1", "name": " ", "price": 19.90}
            name  | {"sku": "SKU-1", "name": "a\\u0000b", "price": 19.90}
            price | {"sku": "SKU-1", "name": "Desk lamp"}
            price | {"sku": "SKU-1", "name": "Desk lamp", "price": -1}
            price | {"sku": "SKU-1", "name": "Desk lamp", "price": 1.999}
            price | {"sku": "SKU-1", "name": "Desk lamp", "price": 12345678901}
            price | {"sku": "SKU-1", "name": "Desk lamp", "price": "abc"}
            """)
    void createWithInvalidFieldReturns400(String field, String body) {
        assertInvalidField(post(body), field);
        verifyNoInteractions(service);
    }

    @Test
    void createWithTooLongNameReturns400() {
        assertInvalidField(post(CREATE_BODY.replace("Desk lamp", "x".repeat(201))), "name");
    }

    @Test
    void everyInvalidFieldIsListed() {
        assertThat(post("{}")).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder("sku", "name", "price");
    }

    @Test
    void malformedJsonReturns400() {
        assertProblem(post("{not json"), HttpStatus.BAD_REQUEST);
    }

    @Test
    void createWithDuplicateSkuReturns409() {
        given(service.create(any(), any(), any()))
                .willThrow(new DuplicateSkuException("SKU-1", new RuntimeException("uk_products_sku")));

        assertProblem(post(CREATE_BODY), HttpStatus.CONFLICT);
    }

    @Test
    void getReturns200() {
        given(service.get(ID)).willReturn(PRODUCT);

        assertThat(mvc.get().uri("/api/products/{id}", ID)).hasStatusOk()
                .bodyJson().isStrictlyEqualTo(PRODUCT_JSON);
    }

    @Test
    void getUnknownProductReturns404() {
        given(service.get(ID)).willThrow(new ProductNotFoundException(ID));

        assertProblem(mvc.get().uri("/api/products/{id}", ID).exchange(), HttpStatus.NOT_FOUND);
    }

    @Test
    void getWithMalformedIdReturns400() {
        assertInvalidField(mvc.get().uri("/api/products/not-a-uuid").exchange(), "id");
    }

    @Test
    void searchReturns200WithTheRequestedPage() {
        given(service.search("lamp", new PageQuery(1, 5))).willReturn(new PageResult<>(List.of(PRODUCT), 6));

        assertThat(mvc.get().uri("/api/products?name=lamp&page=1&size=5")).hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items": [%s], "page": 1, "size": 5, "total": 6}""".formatted(PRODUCT_JSON));
    }

    @Test
    void searchWithoutParametersUsesDefaults() {
        given(service.search("", new PageQuery(0, 20))).willReturn(new PageResult<>(List.of(), 0));

        assertThat(mvc.get().uri("/api/products")).hasStatusOk();

        verify(service).search("", new PageQuery(0, 20));
    }

    @ParameterizedTest
    @CsvSource({"page, -1", "page, 1000001", "page, abc", "size, 0", "size, 101"})
    void searchWithInvalidPageReturns400(String parameter, String value) {
        var result = mvc.get().uri("/api/products?{parameter}={value}", parameter, value).exchange();

        assertInvalidField(result, parameter);
        verifyNoInteractions(service);
    }

    @Test
    void searchWithNulCharacterReturns400() {
        assertInvalidField(mvc.get().uri("/api/products?name={name}", "\0").exchange(), "name");
        verifyNoInteractions(service);
    }

    @Test
    void updateReturns200() {
        given(service.update(ID, "Desk lamp", PRICE, 3)).willReturn(PRODUCT);

        assertThat(put(UPDATE_BODY)).hasStatusOk().bodyJson().isStrictlyEqualTo(PRODUCT_JSON);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            version | {"name": "Desk lamp", "price": 19.90}
            name    | {"price": 19.90, "version": 3}
            name    | {"name": "a\\u0000b", "price": 19.90, "version": 3}
            price   | {"name": "Desk lamp", "version": 3}
            """)
    void updateWithInvalidFieldReturns400(String field, String body) {
        assertInvalidField(put(body), field);
        verifyNoInteractions(service);
    }

    @Test
    void updateUnknownProductReturns404() {
        given(service.update(any(), any(), any(), anyLong())).willThrow(new ProductNotFoundException(ID));

        assertProblem(put(UPDATE_BODY), HttpStatus.NOT_FOUND);
    }

    @Test
    void updateWithOutdatedVersionReturns409() {
        given(service.update(any(), any(), any(), anyLong())).willThrow(new ConcurrentUpdateException(ID, null));

        assertProblem(put(UPDATE_BODY), HttpStatus.CONFLICT);
    }

    @Test
    void deleteReturns204() {
        assertThat(mvc.delete().uri("/api/products/{id}", ID)).hasStatus(HttpStatus.NO_CONTENT)
                .body().isEmpty();

        verify(service).delete(ID);
    }

    @Test
    void deleteUnknownProductReturns404() {
        willThrow(new ProductNotFoundException(ID)).given(service).delete(ID);

        assertProblem(mvc.delete().uri("/api/products/{id}", ID).exchange(), HttpStatus.NOT_FOUND);
    }

    @ParameterizedTest
    @ValueSource(strings = {"relation \"products\" does not exist", "E11000 duplicate key error collection: products"})
    void unexpectedErrorReturns500WithoutDetails(String databaseMessage) {
        given(service.get(ID)).willThrow(new IllegalStateException(databaseMessage));

        assertProblem(mvc.get().uri("/api/products/{id}", ID).exchange(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri("/api/products").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private MvcTestResult put(String body) {
        return mvc.put().uri("/api/products/{id}", ID).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static void assertInvalidField(MvcTestResult result, String field) {
        assertProblem(result, HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().contains(field);
    }

    /**
     * Checks the format shared by all errors, and that nothing internal is disclosed. The request path
     * is removed first, because it legitimately contains the word "products".
     */
    private static void assertProblem(MvcTestResult result, HttpStatus status) {
        assertThat(result).hasStatus(status).hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.status").isEqualTo(status.value());
        assertThat(result).bodyText().satisfies(body -> assertThat(body.replace("/api/products", ""))
                .doesNotContain("products", "Exception", "stackTrace", "\"trace\"", "at com.", "at org."));
    }
}
