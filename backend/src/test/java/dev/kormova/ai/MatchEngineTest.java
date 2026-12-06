package dev.kormova.ai;

import dev.kormova.ai.match.*;
import dev.kormova.ai.match.MatchModels.CandidateSnapshot;
import dev.kormova.ai.match.MatchModels.JobSnapshot;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.job.EmploymentType;
import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.WorkMode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MatchEngineTest {
    private final SkillCatalog catalog = new SkillCatalog();
    private final MatchEngine engine = new MatchEngine(List.of(new SkillFactor(catalog), new ExperienceFactor(), new TitleFactor(),
            new WorkModeFactor(), new SalaryFactor(), new SemanticFactor()), catalog);

    private final JobSnapshot job = new JobSnapshot(1L, "Senior Java Engineer", List.of("Java", "Spring Boot", "PostgreSQL", "Kubernetes"),
            ExperienceLevel.SENIOR, WorkMode.REMOTE, EmploymentType.FULL_TIME, 3000, 4500);

    private CandidateSnapshot candidate(Set<String> skills, int years, WorkMode mode, int salary) {
        return new CandidateSnapshot(7L, Set.copyOf(catalog.canonicalAll(skills)), years, mode, salary, "Java Engineer", "Backend engineer");
    }

    @Test
    void strongCandidateOutscoresWeakOneWithExplanations() {
        var strong = engine.score(new MatchContext(candidate(Set.of("Java", "Spring Boot", "PostgreSQL", "Kubernetes"), 7, WorkMode.REMOTE, 4000), job, null));
        var weak = engine.score(new MatchContext(candidate(Set.of("Photoshop"), 1, WorkMode.ONSITE, 9000), job, null));
        assertThat(strong.score()).isGreaterThan(weak.score()).isGreaterThanOrEqualTo(65);
        assertThat(weak.score()).isLessThan(45);
        assertThat(strong.missingSkills()).isEmpty();
        assertThat(weak.missingSkills()).hasSize(4);
        assertThat(strong.reasons()).isNotEmpty().first().matches(MatchModels.Reason::positive);
        assertThat(strong.semantic()).isFalse();
    }

    @Test
    void semanticSimilarityJoinsWhenAvailable() {
        var ctx = new MatchContext(candidate(Set.of("Java"), 5, WorkMode.REMOTE, 4000), job, 0.82);
        var result = engine.score(ctx);
        assertThat(result.semantic()).isTrue();
        assertThat(result.factors()).extracting(MatchModels.FactorView::key).hasSizeGreaterThanOrEqualTo(5);
    }

    @Test
    void labelsBands() {
        assertThat(MatchEngine.label(85)).isEqualTo("Excellent match");
        assertThat(MatchEngine.label(70)).isEqualTo("Strong match");
        assertThat(MatchEngine.label(50)).isEqualTo("Fair match");
        assertThat(MatchEngine.label(10)).isEqualTo("Low match");
    }
}
