package dev.kormova.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MockInterviewServiceTest {
    @Test
    void normalizeFillsGapsLeftByTheModel() {
        var q = MockInterviewService.normalize(new MockInterviewService.Question("Explain CAP theorem", null, null, null));
        assertThat(q.type()).isEqualTo("technical");
        assertThat(q.focus()).isEqualTo("General");
        assertThat(q.tip()).isNotBlank();
    }

    @Test
    void normalizeKeepsProvidedValues() {
        var q = MockInterviewService.normalize(new MockInterviewService.Question("Tell me about a conflict", "behavioral", "Teamwork", "Use STAR"));
        assertThat(q).extracting("type", "focus", "tip").containsExactly("behavioral", "Teamwork", "Use STAR");
    }
}
