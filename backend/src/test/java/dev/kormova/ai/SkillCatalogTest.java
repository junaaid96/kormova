package dev.kormova.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SkillCatalogTest {
    private final SkillCatalog catalog = new SkillCatalog();

    @Test
    void canonicalisesAliasesAndKeepsUnknownSkills() {
        assertThat(catalog.canonicalAll(List.of("java", "Java", " Quantum Knitting "))).hasSize(2).contains("Quantum Knitting");
        assertThat(catalog.canonical(null)).isEmpty();
    }

    @Test
    void extractsSkillsFromFreeText() {
        var skills = catalog.extract("Built microservices in Java with Spring Boot, PostgreSQL and Docker on AWS.");
        assertThat(skills).contains(catalog.canonical("java"), catalog.canonical("docker"));
        assertThat(catalog.extract("  ")).isEmpty();
    }

    @Test
    void givesFullCreditForExactAndNoneForUnrelated() {
        var java = catalog.canonical("java");
        assertThat(catalog.credit(java, Set.of(java))).isEqualTo(1.0);
        assertThat(catalog.credit(java, Set.of("Watercolour painting"))).isZero();
    }
}
