package dev.kormova.ai.match;

import dev.kormova.ai.SkillCatalog;
import dev.kormova.ai.match.MatchModels.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Explainable candidate-job scoring: a weighted composite of {@link MatchFactor}s. Pure and deterministic for a given
 * context, so it is unit-tested without Spring and gives the same answer with or without an AI provider
 * (the semantic factor simply joins in when embeddings exist).
 */
@Component
public class MatchEngine {
    private final List<MatchFactor> factors;
    private final SkillCatalog catalog;

    public MatchEngine(List<MatchFactor> factors, SkillCatalog catalog) {
        this.factors = factors;
        this.catalog = catalog;
    }

    public MatchResult score(MatchContext ctx) {
        var results = factors.stream().filter(f -> f.applies(ctx)).map(f -> f.evaluate(ctx)).toList();
        var totalWeight = results.stream().mapToInt(FactorResult::weight).sum();
        var weighted = results.stream().mapToDouble(r -> r.weight() * r.score()).sum();
        var score = (int) Math.round(100 * weighted / Math.max(totalWeight, 1));

        var matched = new ArrayList<String>();
        var missing = new ArrayList<String>();
        for (var skill : catalog.canonicalAll(ctx.job().skills())) {
            if (catalog.credit(skill, ctx.candidate().skills()) > 0) matched.add(skill);
            else missing.add(skill);
        }
        var reasons = new ArrayList<Reason>();
        results.forEach(r -> reasons.addAll(r.reasons()));
        reasons.sort((a, b) -> Boolean.compare(b.positive(), a.positive()));
        var views = results.stream().map(r -> new FactorView(r.key(), r.label(), r.weight(), (int) Math.round(r.score() * 100))).toList();
        return new MatchResult(score, label(score), matched, missing, views, reasons, ctx.semanticSimilarity() != null);
    }

    public static String label(int score) {
        if (score >= 80) return "Excellent match";
        if (score >= 65) return "Strong match";
        if (score >= 45) return "Fair match";
        return "Low match";
    }
}
