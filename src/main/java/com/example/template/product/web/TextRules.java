package com.example.template.product.web;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Validation rules shared by the texts that the API receives.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class TextRules {

    /**
     * Regular expression that accepts any text without the NUL character. PostgreSQL cannot store it
     * while MongoDB can, so it is refused to behave the same on both.
     */
    static final String WITHOUT_NUL = "[^\\x00]*";

    /** Message returned when {@link #WITHOUT_NUL} is violated. */
    static final String WITHOUT_NUL_MESSAGE = "must not contain the NUL character";
}
