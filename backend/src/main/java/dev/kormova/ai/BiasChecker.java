package dev.kormova.ai;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Inclusive-language and quality checker for job descriptions. Deterministic (lexicon + structure rules based on
 * published research on gender-coded wording), so it runs instantly on every keystroke and without any AI provider.
 */
@Component
public class BiasChecker {

    public enum Severity {INFO, WARNING, HIGH}

    public record Issue(String phrase, String category, String message, List<String> suggestions, Severity severity, int start) {
    }

    public record Report(int score, String label, List<Issue> issues, Map<String, Integer> byCategory, int words,
                         int avgSentenceLength, int youCount, int weCount, String rewritten) {
    }

    private record Rule(Pattern pattern, String category, String message, List<String> suggestions, Severity severity) {
    }

    private final List<Rule> rules = new ArrayList<>();

    public BiasChecker() {
        // Gender-coded (masculine) wording discourages many women from applying
        rule("\\b(aggressive|aggressively)\\b", "Gender-coded", "Masculine-coded word", Severity.WARNING, "proactive", "bold");
        rule("\\b(dominant|dominate|dominating)\\b", "Gender-coded", "Masculine-coded word", Severity.WARNING, "lead", "excel in");
        rule("\\b(competitive)\\b(?! (salary|pay|compensation|benefits|package))", "Gender-coded", "Masculine-coded word", Severity.INFO, "motivated", "driven");
        rule("\\b(fearless|headstrong|forceful)\\b", "Gender-coded", "Masculine-coded word", Severity.WARNING, "confident", "resilient");
        rule("\\b(he|him|his)\\b", "Gender-coded", "Gendered pronoun", Severity.HIGH, "they", "their", "you");
        rule("\\b(guys)\\b", "Gender-coded", "Gendered group noun", Severity.WARNING, "everyone", "team", "folks");
        rule("\\b(manpower|chairman|salesman|salesmen|foreman|manned)\\b", "Gender-coded", "Gendered job word", Severity.HIGH, "workforce", "chairperson", "salesperson", "staffed");
        rule("\\b(brotherhood|fraternity)\\b", "Gender-coded", "Gendered word", Severity.WARNING, "community", "team");
        // Hype / exclusionary jargon
        rule("\\b(rock ?stars?|ninjas?|gurus?|wizards?|unicorns?|superheroes|superhero|jedi)\\b", "Jargon", "Hype title puts off experienced and diverse candidates", Severity.WARNING, "expert", "specialist", "experienced engineer");
        rule("\\b(work hard,? play hard|crush(ing)? it|beast mode|hustle)\\b", "Jargon", "Bro-culture phrasing", Severity.WARNING, "we care about impact and balance");
        // Age bias
        rule("\\b(young|youthful)\\b", "Age bias", "Implies an age preference", Severity.HIGH, "motivated", "curious");
        rule("\\b(digital natives?)\\b", "Age bias", "Implies an age preference", Severity.HIGH, "fluent with digital tools");
        rule("\\b(recent graduates? only|fresh graduates?)\\b", "Age bias", "Excludes career changers and older candidates", Severity.WARNING, "early-career candidates");
        rule("\\b(high[- ]energy|energetic)\\b", "Age bias", "Often read as an age preference", Severity.INFO, "enthusiastic", "engaged");
        rule("\\b(no more than|maximum of|max\\.?) \\d+ years", "Age bias", "Experience caps exclude experienced candidates", Severity.HIGH, "describe the scope instead of capping years");
        // Exclusionary / ableist
        rule("\\b(native (english )?speakers?|perfect english|mother tongue)\\b", "Exclusionary", "Excludes fluent non-native speakers", Severity.HIGH, "fluent in English", "professional working proficiency in English");
        rule("\\b(culture fit)\\b", "Exclusionary", "Encourages hiring people who are alike", Severity.WARNING, "culture add", "values alignment");
        rule("\\b(able[- ]bodied|clean[- ]shaven)\\b", "Exclusionary", "Excludes people unnecessarily", Severity.HIGH, "describe the actual physical requirement, if any");
        rule("\\b(crazy|insane|lame|ocd|spaz)\\b", "Ableist", "Ableist slang", Severity.WARNING, "intense", "detail-oriented", "remarkable");
        rule("\\b(must be able to (stand|walk|lift|see|hear))\\b", "Ableist", "Check the requirement is essential and add 'with or without accommodation'", Severity.INFO, "able to perform the duties, with or without reasonable accommodation");
        rule("\\b(no (employment )?gaps)\\b", "Exclusionary", "Penalises caregivers and people returning to work", Severity.HIGH, "remove this requirement");
    }

    private void rule(String regex, String category, String message, Severity severity, String... suggestions) {
        rules.add(new Rule(Pattern.compile(regex, Pattern.CASE_INSENSITIVE), category, message, List.of(suggestions), severity));
    }

    public Report check(String text, boolean salaryPublished) {
        var source = text == null ? "" : text;
        var issues = new ArrayList<Issue>();
        for (var rule : rules) {
            var m = rule.pattern().matcher(source);
            while (m.find()) {
                issues.add(new Issue(m.group(), rule.category(), rule.message(), rule.suggestions(), rule.severity(), m.start()));
            }
        }
        var bullets = (int) source.lines().filter(l -> l.trim().matches("^([-*•]|\\d+[.)])\\s+.*")).count();
        var yearsDemand = Pattern.compile("(\\d{1,2})\\+? years", Pattern.CASE_INSENSITIVE).matcher(source).results()
                .mapToInt(r -> Integer.parseInt(r.group(1))).max().orElse(0);
        if (yearsDemand >= 10) issues.add(new Issue(yearsDemand + "+ years", "Requirements", "Very high experience demands shrink the pool; focus on skills and outcomes", List.of("describe the outcomes you need"), Severity.WARNING, -1));
        if (bullets > 14) issues.add(new Issue(bullets + " bullet points", "Requirements", "Long requirement lists deter qualified candidates, especially women; keep must-haves short and mark nice-to-haves", List.of("split into must-have and nice-to-have"), Severity.INFO, -1));
        if (!salaryPublished) issues.add(new Issue("No salary range", "Transparency", "Postings with a salary range get more and better-matched applicants", List.of("add a salary range"), Severity.WARNING, -1));

        var sentences = Arrays.stream(source.split("[.!?\\n]+")).map(String::trim).filter(s -> s.split("\\s+").length > 2).toList();
        var words = source.isBlank() ? 0 : source.trim().split("\\s+").length;
        var avg = sentences.isEmpty() ? 0 : (int) Math.round(sentences.stream().mapToInt(s -> s.split("\\s+").length).average().orElse(0));
        if (avg > 28) issues.add(new Issue("Long sentences", "Readability", "Average sentence is " + avg + " words; aim for under 20", List.of("split long sentences"), Severity.INFO, -1));
        if (words > 0 && words < 120) issues.add(new Issue("Short description", "Readability", "Only " + words + " words; candidates want to know the team, the work and the impact", List.of("add context about the team and impact"), Severity.INFO, -1));
        var you = count(source, "\\byou(r|'ll|'re)?\\b");
        var we = count(source, "\\b(we|our|us)\\b");
        if (words > 80 && you == 0) issues.add(new Issue("No 'you'", "Tone", "Speak to the candidate directly ('you will...')", List.of("rewrite responsibilities as 'You will...'"), Severity.INFO, -1));

        int penalty = issues.stream().mapToInt(i -> switch (i.severity()) {
            case HIGH -> 15;
            case WARNING -> 8;
            case INFO -> 3;
        }).sum();
        var score = Math.max(0, 100 - penalty);
        var label = score >= 85 ? "Inclusive" : score >= 65 ? "Mostly inclusive" : score >= 40 ? "Needs work" : "Likely to deter applicants";
        var byCategory = new TreeMap<String, Integer>();
        issues.forEach(i -> byCategory.merge(i.category(), 1, Integer::sum));
        issues.sort(Comparator.comparing(Issue::severity).reversed().thenComparing(Issue::start));
        return new Report(score, label, issues, byCategory, words, avg, you, we, autoFix(source));
    }

    /** Replaces flagged words with their first suggestion when it is a simple word swap. */
    public String autoFix(String text) {
        var out = text == null ? "" : text;
        for (var rule : rules) {
            var replacement = rule.suggestions().getFirst();
            if (replacement.split("\\s+").length > 3 || replacement.startsWith("describe") || replacement.startsWith("remove")) continue;
            out = rule.pattern().matcher(out).replaceAll(r -> preserveCase(r.group(), replacement));
        }
        return out;
    }

    private static String preserveCase(String original, String replacement) {
        if (!original.isEmpty() && Character.isUpperCase(original.charAt(0))) {
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement;
    }

    private static int count(String text, String regex) {
        return (int) Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text).results().count();
    }
}
