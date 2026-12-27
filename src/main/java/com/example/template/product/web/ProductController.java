package com.example.template.product.web;

import com.example.template.product.application.ProductService;
import com.example.template.product.domain.PageQuery;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST API of products. Errors are converted to responses by {@link ApiExceptionHandler}.
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final int MAX_SIZE = 100;

    /** Keeps {@code page * size} within an {@code int}, the limit of both databases' drivers. */
    private static final int MAX_PAGE = 1_000_000;

    private final ProductService service;

    /**
     * Creates a product.
     *
     * @param request data of the product
     * @return 201 with the created product and its address in the {@code Location} header
     */
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        var product = service.create(request.sku(), request.name(), request.price());
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{id}")
                .build(product.id());
        return ResponseEntity.created(location).body(ProductResponse.from(product));
    }

    /**
     * Returns a product.
     *
     * @param id identifier of the product
     * @return the product
     */
    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(service.get(id));
    }

    /**
     * Searches products by name, ignoring case.
     *
     * @param name text contained in the name; if missing, every product matches
     * @param page zero-based page index
     * @param size page size, from 1 to 100
     * @return the requested page, ordered by sku
     */
    @GetMapping
    public PageResponse<ProductResponse> search(
            @RequestParam(defaultValue = "")
            @Pattern(regexp = TextRules.WITHOUT_NUL, message = TextRules.WITHOUT_NUL_MESSAGE)
            String name,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_SIZE) int size) {
        var query = new PageQuery(page, size);
        return PageResponse.from(service.search(name, query), query, ProductResponse::from);
    }

    /**
     * Changes the details of a product.
     *
     * @param id      identifier of the product
     * @param request new details and version they are based on
     * @return the changed product, with its new version
     */
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return ProductResponse.from(service.update(id, request.name(), request.price(), request.version()));
    }

    /**
     * Deletes a product, answering 204 without a body.
     *
     * @param id identifier of the product
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
