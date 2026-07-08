package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientConstructionTest {

    @Test
    void requiresNonEmptyApiKey() {
        assertThrows(EmailZenoException.class, () -> EmailZenoClient.builder(null));
        assertThrows(EmailZenoException.class, () -> EmailZenoClient.builder(""));
    }

    @Test
    void rejectsNonHttpsBaseUrlByDefault() {
        EmailZenoException ex = assertThrows(
                EmailZenoException.class,
                () -> EmailZenoClient.builder("ec_test_EXAMPLE").baseUrl("http://example.com/api").build());
        assertTrue(ex.getMessage().contains("https"));
    }

    @Test
    void allowsNonHttpsBaseUrlWhenExplicitlyAllowed() {
        assertDoesNotThrow(() -> EmailZenoClient.builder("ec_test_EXAMPLE")
                .baseUrl("http://127.0.0.1:1/api")
                .allowInsecure(true)
                .build());
    }
}
