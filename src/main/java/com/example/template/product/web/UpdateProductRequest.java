package com.example.template.product.web;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of the request that changes a product.
 *
 * @param name    new name, at most 200 characters
 * @param price   new price with at most 2 decimals, not negative
 * @param version version returned by the last read, required to detect concurrent changes
 */
public record UpdateProductRequest(
        @NotBlank @Size(max = 200)
        @Pattern(regexp = TextRules.WITHOUT_NUL, message = TextRules.WITHOUT_NUL_MESSAGE)
        String name,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotNull Long version) {
}
