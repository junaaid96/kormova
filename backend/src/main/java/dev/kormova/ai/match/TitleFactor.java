package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Keyword fallback for {@link SemanticFactor}: compares the desired title/headline with the job title. */
@Component
@Order(6)
public class TitleFactor implements MatchFactor {
    private static final Set<String> STOP = Set.of("and", "of", "the", "a", "for", "senior", "junior", "lead", "mid", "sr", "jr", "principal", "staff", "i", "ii", "iii", "-", "&");

    @Override
    public boolean applies(MatchContext ctx) {
        return ctx.semanticSimilarity() == null;
    }

    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var wanted = tokens(ctx.candidate().desiredTitle() + " " + ctx.candidate().headline());
        var title = tokens(ctx.job().title());
        if (wanted.isEmpty() || title.isEmpty()) {
            return new FactorResult("title", "Role fit", 15, 0.5, List.of(new Reason(true, "Add a desired title to sharpen matching")));
        }
        var overlap = title.stream().filter(wanted::contains).count();
        var score = Math.min(1.0, overlap / (double) Math.min(title.size(), 2));
        var reason = score >= 0.5 ? new Reason(true, "The title matches what you are looking for")
                : new Reason(false, "Different from your desired role");
        return new FactorResult("title", "Role fit", 15, score, List.of(reason));
    }

    static Set<String> tokens(String s) {
        if (s == null) return Set.of();
        return Arrays.stream(s.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+"))
                .filter(t -> t.length() > 1 && !STOP.contains(t) && !t.equals("null"))
                .collect(Collectors.toSet());
    }
}
