package com.example.template.config;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Names of the Spring profiles that select the database. This is the only place where they are
 * written, so every other class refers to these constants.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DatabaseProfiles {

    /** Selects PostgreSQL, accessed through JPA. */
    public static final String POSTGRES = "postgres";

    /** Selects MongoDB. */
    public static final String MONGO = "mongo";

    /** Every database profile, without duplicates and in the order used by error messages. */
    public static final List<String> ALL = List.of(POSTGRES, MONGO);
}
