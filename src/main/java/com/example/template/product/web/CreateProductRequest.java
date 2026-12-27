package com.example.template.product.web;

import com.example.template.product.domain.Product;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of the request that creates a product.
 *
 * @param sku   unique code, in the format defined by {@link Product#SKU_FORMAT}
 * @param name  descriptive name, at most 200 characters
 * @param price price with at most 2 decimals, not negative
 */
public record CreateProductRequest(
        @NotNull @Pattern(regexp = Product.SKU_FORMAT) String sku,
        @NotBlank @Size(max = 200)
        @Pattern(regexp = TextRules.WITHOUT_NUL, message = TextRules.WITHOUT_NUL_MESSAGE)
        String name,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price) {
}
