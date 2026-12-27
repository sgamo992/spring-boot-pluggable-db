package com.example.template.config;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

/**
 * Verifies which combinations of active profiles {@link DatabaseProfileGuard} accepts.
 */
class DatabaseProfileGuardTest {

    @SuppressWarnings("unused") // read by @FieldSource
    private static final Iterable<String> DATABASE_PROFILES = DatabaseProfiles.ALL;

    @Test
    void noDatabaseProfileIsRejected() {
        assertThatIllegalStateException()
                .isThrownBy(() -> check("local"))
                .withMessageContaining("Allowed: " + DatabaseProfiles.ALL)
                .withMessageContaining("Database profiles found: []")
                .withMessageContaining("Active profiles: [local]")
                .withMessageContaining("--spring.profiles.active=");
    }

    @Test
    void noProfileAtAllIsRejected() {
        assertThatIllegalStateException().isThrownBy(() -> check());
    }

    @Test
    void moreThanOneDatabaseProfileIsRejected() {
        assertThatIllegalStateException()
                .isThrownBy(() -> check(DatabaseProfiles.POSTGRES, DatabaseProfiles.MONGO))
                .withMessageContaining("Database profiles found: " + DatabaseProfiles.ALL);
    }

    @ParameterizedTest
    @FieldSource("DATABASE_PROFILES")
    void singleDatabaseProfileIsAccepted(String profile) {
        assertThatNoException().isThrownBy(() -> check(profile));
    }

    @ParameterizedTest
    @FieldSource("DATABASE_PROFILES")
    void databaseProfileWithUnrelatedProfileIsAccepted(String profile) {
        assertThatNoException().isThrownBy(() -> check("local", profile));
    }

    private static void check(String... activeProfiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(activeProfiles);
        new DatabaseProfileGuard().postProcessEnvironment(environment, new SpringApplication());
    }
}
