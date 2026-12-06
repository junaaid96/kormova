package dev.kormova.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BiasCheckerTest {
    private final BiasChecker checker = new BiasChecker();

    @Test
    void flagsCodedLanguageAndMissingSalary() {
        var report = checker.check("We need an aggressive rockstar ninja. He must be a young, dominant digital native.", false);
        assertThat(report.issues()).extracting(BiasChecker.Issue::phrase)
                .anySatisfy(p -> assertThat(p.toLowerCase()).contains("aggressive"))
                .anySatisfy(p -> assertThat(p.toLowerCase()).isEqualTo("he"));
        assertThat(report.byCategory()).containsKey("Gender-coded");
        assertThat(report.score()).isLessThan(70);
    }

    @Test
    void inclusiveTextScoresWell() {
        var report = checker.check("""
                You will build reliable services with a friendly team. We offer flexible hours, parental leave
                and mentoring. You collaborate with product and design to ship features that customers love.""", true);
        assertThat(report.score()).isGreaterThanOrEqualTo(80);
        assertThat(report.issues()).noneMatch(i -> i.severity() == BiasChecker.Severity.HIGH);
    }

    @Test
    void competitiveSalaryIsNotFlagged() {
        var report = checker.check("We offer a competitive salary and benefits.", true);
        assertThat(report.issues()).noneMatch(i -> i.phrase().equalsIgnoreCase("competitive"));
    }

    @Test
    void autoFixRemovesGenderedPronouns() {
        var fixed = checker.autoFix("He will lead his team aggressively.");
        assertThat(fixed.toLowerCase()).doesNotContainPattern("\\bhe\\b").doesNotContain("aggressively");
    }
}
