package dev.kormova.ai.resume;

import dev.kormova.ai.SkillCatalog;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based resume parser: contact details, links, skills (via {@link SkillCatalog}), dated experience entries,
 * education and total years. Always available and fast; the AI parser builds on top of its result.
 */
@Component
public class HeuristicResumeParser implements ResumeParser {
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern PHONE = Pattern.compile("(\\+?\\d[\\d\\s().-]{7,}\\d)");
    private static final Pattern URL = Pattern.compile("(https?://)?(www\\.)?(linkedin\\.com/in/[\\w-]+|github\\.com/[\\w-]+|[\\w-]+\\.(dev|io|me|com)/?[\\w/-]*)", Pattern.CASE_INSENSITIVE);
    private static final String MONTH = "(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\.?";
    private static final Pattern RANGE = Pattern.compile("((?:" + MONTH + "\\s+)?(?:19|20)\\d{2})\\s*(?:-|–|—|to)\\s*((?:" + MONTH + "\\s+)?(?:19|20)\\d{2}|present|current|now|today)", Pattern.CASE_INSENSITIVE);
    private static final Pattern YEARS = Pattern.compile("(\\d{1,2})\\+?\\s+years?", Pattern.CASE_INSENSITIVE);
    private static final Pattern YEAR = Pattern.compile("(19|20)\\d{2}");
    private static final Pattern DEGREE = Pattern.compile("\\b(B\\.?Sc|BSc|B\\.?S\\.?|B\\.?A\\.?|BBA|MBA|M\\.?Sc|MSc|M\\.?S\\.?|M\\.?A\\.?|Ph\\.?D|Bachelor(?:'s)?|Master(?:'s)?|Diploma|Doctorate|HSC|SSC)\\b[^,\\n]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCHOOL = Pattern.compile("([A-Z][\\w&.'-]*(?:\\s+(?:of|and|&|[A-Z][\\w&.'-]*))*\\s+(?:University|College|Institute|School|Academy)(?:\\s+of\\s+[A-Z][\\w&.'-]*(?:\\s+[A-Z][\\w&.'-]*)*)?|(?:University|Institute)\\s+of\\s+[A-Z][\\w&.'-]*(?:\\s+(?:and\\s+)?[A-Z][\\w&.'-]*)*)");
    private static final Set<String> SECTION_WORDS = Set.of("experience", "education", "skills", "summary", "profile", "projects", "contact", "work experience", "professional experience", "certifications", "languages", "about");

    private final SkillCatalog catalog;

    public HeuristicResumeParser(SkillCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public Optional<ParsedResume> parse(String text) {
        if (text == null || text.isBlank()) return Optional.empty();
        var lines = text.lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
        var email = first(EMAIL.matcher(text));
        var phone = Optional.ofNullable(first(PHONE.matcher(text))).map(String::trim).filter(p -> p.replaceAll("\\D", "").length() >= 8).orElse(null);
        var links = new LinkedHashSet<String>();
        var um = URL.matcher(text);
        while (um.find()) {
            var link = um.group();
            if (link.contains("@") || (email != null && email.contains(link))) continue;
            if (link.toLowerCase().matches(".*(linkedin|github)\\..*") || link.toLowerCase().startsWith("http")) links.add(link.startsWith("http") ? link : "https://" + link);
        }
        var name = lines.stream().limit(5).filter(HeuristicResumeParser::looksLikeName).findFirst().orElse(null);
        String headline = null;
        if (name != null) {
            var idx = lines.indexOf(name);
            if (idx + 1 < lines.size()) {
                var next = lines.get(idx + 1);
                if (next.length() <= 90 && !EMAIL.matcher(next).find() && !PHONE.matcher(next).find() && !isSection(next)) headline = next.replaceAll("[|•·]+", "·").trim();
            }
        }
        var experiences = experiences(lines);
        var educations = educations(lines);
        var years = years(text, experiences);
        var summary = section(lines, Set.of("summary", "profile", "about", "about me", "objective"));
        var location = lines.stream().limit(8).map(l -> {
            var m = Pattern.compile("\\b(Dhaka|Chattogram|Chittagong|Sylhet|Khulna|Bangladesh|London|Berlin|Toronto|New York|San Francisco|Remote|Singapore|Bangalore|Bengaluru|Dubai|Amsterdam)\\b[\\w ,]*", Pattern.CASE_INSENSITIVE).matcher(l);
            return m.find() ? m.group().replaceAll("[|•·].*$", "").trim() : null;
        }).filter(Objects::nonNull).findFirst().orElse(null);
        var skills = catalog.extract(text);
        var notes = new ArrayList<String>();
        if (experiences.isEmpty()) notes.add("No dated work experience found; add it manually");
        if (skills.size() < 5) notes.add("Few known skills detected; review the skills list");
        return Optional.of(new ParsedResume(name, email, phone, location, headline, summary, years, skills, experiences, educations,
                List.copyOf(links), "heuristic", notes));
    }

    private static String first(Matcher m) {
        return m.find() ? m.group() : null;
    }

    static boolean looksLikeName(String line) {
        if (line.length() > 40 || line.matches(".*[\\d@/:].*") || isSection(line)) return false;
        var words = line.split("\\s+");
        if (words.length < 2 || words.length > 4) return false;
        return Arrays.stream(words).allMatch(w -> w.matches("[A-Z][a-zA-Z'.-]*") || w.matches("[A-Z]+"));
    }

    private static boolean isSection(String line) {
        return SECTION_WORDS.contains(line.toLowerCase().replaceAll("[:#*]", "").trim());
    }

    private static String section(List<String> lines, Set<String> headings) {
        for (int i = 0; i < lines.size(); i++) {
            if (headings.contains(lines.get(i).toLowerCase().replaceAll("[:#*]", "").trim())) {
                var sb = new StringBuilder();
                for (int j = i + 1; j < lines.size() && !isSection(lines.get(j)); j++) {
                    if (sb.length() > 600) break;
                    sb.append(lines.get(j)).append(' ');
                }
                var s = sb.toString().trim();
                return s.isEmpty() ? null : s;
            }
        }
        return null;
    }

    private List<ParsedResume.Job> experiences(List<String> lines) {
        var out = new ArrayList<ParsedResume.Job>();
        var inEducation = false;
        for (int i = 0; i < lines.size() && out.size() < 8; i++) {
            var line = lines.get(i);
            var lower = line.toLowerCase().replaceAll("[:#*]", "").trim();
            if (lower.equals("education")) inEducation = true;
            else if (isSection(line)) inEducation = false;
            if (inEducation) continue;
            var m = RANGE.matcher(line);
            if (!m.find() || SCHOOL.matcher(line).find() || DEGREE.matcher(line).find()) continue;
            var head = line.substring(0, m.start()).replaceAll("[|,(–—-]+\\s*$", "").trim();
            if (head.isEmpty() && i > 0) head = lines.get(i - 1);
            String title = head, company = "";
            for (var sep : List.of(" at ", " @ ", " — ", " – ", " - ", " | ", ", ")) {
                var idx = head.indexOf(sep);
                if (idx > 0) {
                    title = head.substring(0, idx).trim();
                    company = head.substring(idx + sep.length()).replaceAll("[|(].*$", "").trim();
                    break;
                }
            }
            if (company.isEmpty() && i + 1 < lines.size() && !RANGE.matcher(lines.get(i + 1)).find() && lines.get(i + 1).length() < 60) {
                company = lines.get(i + 1);
            }
            var end = m.group(2);
            var current = end.matches("(?i)present|current|now|today");
            var desc = new StringBuilder();
            for (int j = i + 1; j < lines.size() && j <= i + 4; j++) {
                var l = lines.get(j);
                if (RANGE.matcher(l).find() || isSection(l)) break;
                if (l.startsWith("-") || l.startsWith("•") || l.startsWith("*")) desc.append(l.replaceFirst("^[-•*]\\s*", "")).append(' ');
            }
            if (title.length() > 2 && title.length() <= 140) {
                out.add(new ParsedResume.Job(title, company.length() > 140 ? company.substring(0, 140) : company, m.group(1),
                        current ? null : end, current, desc.toString().trim()));
            }
        }
        return out;
    }

    private static List<ParsedResume.School> educations(List<String> lines) {
        var out = new ArrayList<ParsedResume.School>();
        for (int i = 0; i < lines.size() && out.size() < 4; i++) {
            var line = lines.get(i);
            var sm = SCHOOL.matcher(line);
            if (!sm.find()) continue;
            var context = line + " " + (i > 0 ? lines.get(i - 1) : "") + " " + (i + 1 < lines.size() ? lines.get(i + 1) : "");
            var dm = DEGREE.matcher(context);
            String degree = null, field = null;
            if (dm.find()) {
                var d = dm.group().trim();
                var in = d.toLowerCase().indexOf(" in ");
                if (in > 0) {
                    degree = d.substring(0, in).trim();
                    field = d.substring(in + 4).replaceAll("[|,(].*$", "").replaceAll("\\b(19|20)\\d{2}.*$", "").trim();
                } else degree = d.replaceAll("[|,(].*$", "").trim();
            }
            var years = YEAR.matcher(context).results().map(r -> Integer.parseInt(r.group())).sorted().toList();
            out.add(new ParsedResume.School(sm.group().trim(), degree, field, years.isEmpty() ? null : years.getFirst(),
                    years.size() > 1 ? years.getLast() : null));
        }
        return out;
    }

    private static Integer years(String text, List<ParsedResume.Job> jobs) {
        var stated = YEARS.matcher(text).results().mapToInt(r -> Integer.parseInt(r.group(1))).filter(y -> y <= 45).max();
        var now = Year.now().getValue();
        var earliest = jobs.stream().map(j -> YEAR.matcher(j.start())).filter(Matcher::find).mapToInt(m -> Integer.parseInt(m.group())).min();
        if (earliest.isPresent()) {
            var fromJobs = Math.max(0, now - earliest.getAsInt());
            return stated.isPresent() ? Math.max(stated.getAsInt(), Math.min(fromJobs, 45)) : Math.min(fromJobs, 45);
        }
        return stated.isPresent() ? stated.getAsInt() : null;
    }
}
