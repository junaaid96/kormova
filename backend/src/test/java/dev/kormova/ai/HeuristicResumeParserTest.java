package dev.kormova.ai;

import dev.kormova.ai.resume.HeuristicResumeParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HeuristicResumeParserTest {
    private final HeuristicResumeParser parser = new HeuristicResumeParser(new SkillCatalog());

    @Test
    void extractsContactSkillsAndExperience() {
        var text = """
                Nadia Karim
                Senior Backend Engineer
                nadia.karim@example.com | +880 1711 000000 | Dhaka, Bangladesh
                https://github.com/nadiak

                SUMMARY
                Backend engineer with 6 years of experience building APIs in Java, Spring Boot and PostgreSQL.

                SKILLS
                Java, Spring Boot, PostgreSQL, Docker, Kubernetes, AWS

                EXPERIENCE
                Senior Backend Engineer, Nimbus Labs  2021 - Present
                Led the payments platform.
                """;
        var parsed = parser.parse(text).orElseThrow();
        assertThat(parsed.email()).isEqualTo("nadia.karim@example.com");
        assertThat(parsed.fullName()).isEqualTo("Nadia Karim");
        assertThat(parsed.skills()).hasSizeGreaterThanOrEqualTo(4);
        assertThat(parsed.yearsExperience()).isEqualTo(6);
        assertThat(parsed.links()).anyMatch(l -> l.contains("github.com/nadiak"));
        assertThat(parsed.source()).isNotBlank();
    }

    @Test
    void returnsEmptyForBlankText() {
        assertThat(parser.parse("   ")).isEmpty();
    }
}
