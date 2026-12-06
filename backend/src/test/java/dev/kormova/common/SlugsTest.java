package dev.kormova.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlugsTest {
    @Test
    void makesUrlSafeSlugs() {
        assertThat(Slugs.of("Senior Café Engineer (Remote) — Dhaka!")).isEqualTo("senior-cafe-engineer-remote-dhaka");
        assertThat(Slugs.of(null)).isEmpty();
        assertThat(Slugs.of("x".repeat(400))).hasSizeLessThanOrEqualTo(150);
    }
}
