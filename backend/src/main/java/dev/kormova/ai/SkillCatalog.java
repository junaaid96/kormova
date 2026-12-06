package dev.kormova.ai;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Curated skill taxonomy: canonical names, aliases, groups, related skills and a free learning resource for each.
 * Powers deterministic skill extraction (resume parsing, job writer), matching and skill-gap suggestions,
 * so every AI feature still works when no language model is reachable.
 */
@Component
public class SkillCatalog {

    public record Skill(String name, String group, String resourceTitle, String resourceUrl, int learnWeeks,
                        List<String> aliases, List<String> related) {
    }

    private final Map<String, Skill> byName = new LinkedHashMap<>();
    private final Map<String, String> aliasToName = new HashMap<>();
    private final List<Map.Entry<Pattern, String>> patterns = new ArrayList<>();
    /** Everyday words that are also skill aliases: canonicalised when typed as a skill, never extracted from prose. */
    private static final Set<String> AMBIGUOUS = Set.of("go", "ci", "ml", "ts", "rest", "node", "spring", "lean", "excel",
            "hooks", "signals", "containers", "analytics", "presentation", "onboarding", "forecasting", "lambda", "coaching",
            "positioning", "outbound", "monitoring", "retention", "ruby", "rails", "interviewing", "sourcing");

    public SkillCatalog() {
        // --- Languages & core engineering
        add("Java", "Backend", "dev.java Learn", "https://dev.java/learn/", 8, List.of("java 21", "java 25", "jvm"), List.of("Kotlin", "Spring Boot"));
        add("Kotlin", "Backend", "Kotlin docs", "https://kotlinlang.org/docs/getting-started.html", 4, List.of(), List.of("Java", "Android"));
        add("Python", "Backend", "The Python Tutorial", "https://docs.python.org/3/tutorial/", 6, List.of("python3"), List.of("Django", "FastAPI", "Pandas"));
        add("JavaScript", "Frontend", "MDN JavaScript Guide", "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide", 6, List.of("js", "es6", "ecmascript"), List.of("TypeScript", "Node.js"));
        add("TypeScript", "Frontend", "TypeScript Handbook", "https://www.typescriptlang.org/docs/handbook/intro.html", 3, List.of("ts"), List.of("JavaScript", "Angular", "React"));
        add("Go", "Backend", "A Tour of Go", "https://go.dev/tour/", 4, List.of("golang"), List.of("Kubernetes", "Microservices"));
        add("Rust", "Backend", "The Rust Book", "https://doc.rust-lang.org/book/", 8, List.of(), List.of("Go"));
        add("C#", "Backend", "C# docs", "https://learn.microsoft.com/dotnet/csharp/", 6, List.of("c sharp", "csharp"), List.of(".NET"));
        add(".NET", "Backend", ".NET learning path", "https://learn.microsoft.com/training/dotnet/", 6, List.of("dotnet", "asp.net", "asp.net core"), List.of("C#"));
        add("PHP", "Backend", "PHP manual", "https://www.php.net/manual/en/getting-started.php", 4, List.of(), List.of("Laravel"));
        add("Laravel", "Backend", "Laravel docs", "https://laravel.com/docs", 4, List.of(), List.of("PHP"));
        add("Ruby on Rails", "Backend", "Rails Guides", "https://guides.rubyonrails.org/getting_started.html", 5, List.of("rails", "ruby"), List.of());
        add("Spring Boot", "Backend", "Spring guides", "https://spring.io/guides", 6, List.of("spring", "spring framework", "spring mvc", "spring security", "spring data"), List.of("Java", "Microservices"));
        add("Spring AI", "Data & AI", "Spring AI reference", "https://docs.spring.io/spring-ai/reference/", 2, List.of(), List.of("Spring Boot", "LLMs"));
        add("Node.js", "Backend", "Learn Node.js", "https://nodejs.org/en/learn", 4, List.of("node", "nodejs", "express", "express.js", "nestjs"), List.of("JavaScript", "TypeScript"));
        add("Django", "Backend", "Django tutorial", "https://docs.djangoproject.com/en/stable/intro/tutorial01/", 4, List.of(), List.of("Python"));
        add("FastAPI", "Backend", "FastAPI tutorial", "https://fastapi.tiangolo.com/tutorial/", 2, List.of(), List.of("Python"));
        add("REST APIs", "Backend", "MDN HTTP guide", "https://developer.mozilla.org/en-US/docs/Web/HTTP", 2, List.of("rest", "restful", "rest api", "openapi", "api design"), List.of("GraphQL"));
        add("GraphQL", "Backend", "Learn GraphQL", "https://graphql.org/learn/", 2, List.of(), List.of("REST APIs"));
        add("Microservices", "Architecture", "microservices.io patterns", "https://microservices.io/patterns/", 6, List.of("microservice", "distributed systems"), List.of("Kubernetes", "Kafka", "System Design"));
        add("System Design", "Architecture", "System Design Primer", "https://github.com/donnemartin/system-design-primer", 8, List.of("software architecture", "scalability"), List.of("Microservices"));
        add("SQL", "Data", "SQLBolt", "https://sqlbolt.com/", 3, List.of("t-sql", "pl/sql"), List.of("PostgreSQL", "MySQL"));
        add("PostgreSQL", "Data", "PostgreSQL tutorial", "https://www.postgresql.org/docs/current/tutorial.html", 3, List.of("postgres", "psql"), List.of("SQL"));
        add("MySQL", "Data", "MySQL docs", "https://dev.mysql.com/doc/refman/8.4/en/tutorial.html", 3, List.of("mariadb"), List.of("SQL"));
        add("MongoDB", "Data", "MongoDB University", "https://learn.mongodb.com/", 3, List.of("mongo"), List.of());
        add("Redis", "Data", "Redis University", "https://redis.io/learn", 2, List.of(), List.of());
        add("Kafka", "Data", "Apache Kafka quickstart", "https://kafka.apache.org/quickstart", 3, List.of("apache kafka", "event streaming"), List.of("Microservices"));
        add("Elasticsearch", "Data", "Elastic guide", "https://www.elastic.co/guide/index.html", 3, List.of("opensearch", "elk"), List.of());
        // --- Frontend & mobile
        add("React", "Frontend", "react.dev Learn", "https://react.dev/learn", 4, List.of("react.js", "reactjs", "redux", "hooks"), List.of("Next.js", "TypeScript"));
        add("Next.js", "Frontend", "Next.js Learn", "https://nextjs.org/learn", 3, List.of("nextjs"), List.of("React"));
        add("Angular", "Frontend", "angular.dev tutorials", "https://angular.dev/tutorials", 5, List.of("angularjs", "rxjs", "signals"), List.of("TypeScript"));
        add("Vue", "Frontend", "Vue guide", "https://vuejs.org/guide/introduction.html", 3, List.of("vue.js", "vuejs", "nuxt"), List.of("JavaScript"));
        add("HTML & CSS", "Frontend", "MDN Learn web development", "https://developer.mozilla.org/en-US/docs/Learn_web_development", 3, List.of("html", "css", "html5", "css3", "sass", "scss"), List.of("Tailwind CSS"));
        add("Tailwind CSS", "Frontend", "Tailwind docs", "https://tailwindcss.com/docs", 1, List.of("tailwind"), List.of("HTML & CSS"));
        add("Accessibility", "Design", "W3C WAI fundamentals", "https://www.w3.org/WAI/fundamentals/", 2, List.of("a11y", "wcag"), List.of("HTML & CSS", "UI Design"));
        add("Flutter", "Mobile", "Flutter docs", "https://docs.flutter.dev/get-started", 5, List.of("dart"), List.of());
        add("React Native", "Mobile", "React Native docs", "https://reactnative.dev/docs/getting-started", 4, List.of(), List.of("React"));
        add("Android", "Mobile", "Android courses", "https://developer.android.com/courses", 6, List.of("jetpack compose"), List.of("Kotlin"));
        add("iOS", "Mobile", "Apple developer tutorials", "https://developer.apple.com/tutorials/app-dev-training", 6, List.of("swift", "swiftui"), List.of());
        // --- Cloud, DevOps, quality, security
        add("Docker", "DevOps", "Docker get started", "https://docs.docker.com/get-started/", 2, List.of("containers", "docker compose"), List.of("Kubernetes"));
        add("Kubernetes", "DevOps", "Kubernetes tutorials", "https://kubernetes.io/docs/tutorials/", 5, List.of("k8s", "helm"), List.of("Docker"));
        add("AWS", "Cloud", "AWS Skill Builder", "https://skillbuilder.aws/", 6, List.of("amazon web services", "ec2", "s3", "lambda"), List.of("Terraform"));
        add("GCP", "Cloud", "Google Cloud Skills Boost", "https://www.cloudskillsboost.google/", 6, List.of("google cloud", "gke"), List.of("BigQuery"));
        add("Azure", "Cloud", "Microsoft Learn: Azure", "https://learn.microsoft.com/training/azure/", 6, List.of("microsoft azure"), List.of());
        add("Terraform", "DevOps", "Terraform tutorials", "https://developer.hashicorp.com/terraform/tutorials", 3, List.of("infrastructure as code", "iac"), List.of("AWS"));
        add("CI/CD", "DevOps", "GitHub Actions docs", "https://docs.github.com/actions", 2, List.of("ci", "continuous integration", "github actions", "gitlab ci", "jenkins"), List.of("Docker"));
        add("Linux", "DevOps", "Linux Journey", "https://linuxjourney.com/", 3, List.of("bash", "shell scripting", "unix"), List.of());
        add("Git", "Engineering", "Pro Git book", "https://git-scm.com/book/en/v2", 1, List.of("github", "gitlab", "version control"), List.of());
        add("Observability", "DevOps", "OpenTelemetry docs", "https://opentelemetry.io/docs/", 3, List.of("prometheus", "grafana", "monitoring", "opentelemetry"), List.of());
        add("Testing", "Engineering", "Testing in Spring Boot", "https://spring.io/guides/gs/testing-web", 2, List.of("unit testing", "junit", "tdd", "jest", "vitest", "test automation"), List.of("Playwright"));
        add("Playwright", "Engineering", "Playwright docs", "https://playwright.dev/docs/intro", 1, List.of("cypress", "selenium", "e2e testing"), List.of("Testing"));
        add("Security", "Engineering", "OWASP Top 10", "https://owasp.org/www-project-top-ten/", 4, List.of("appsec", "application security", "owasp", "oauth", "cybersecurity"), List.of());
        // --- Data & AI
        add("Machine Learning", "Data & AI", "Google ML Crash Course", "https://developers.google.com/machine-learning/crash-course", 8, List.of("ml", "scikit-learn", "sklearn"), List.of("Python", "Statistics"));
        add("Deep Learning", "Data & AI", "Dive into Deep Learning", "https://d2l.ai/", 10, List.of("neural networks"), List.of("PyTorch", "Machine Learning"));
        add("PyTorch", "Data & AI", "PyTorch tutorials", "https://pytorch.org/tutorials/", 4, List.of(), List.of("Deep Learning"));
        add("TensorFlow", "Data & AI", "TensorFlow tutorials", "https://www.tensorflow.org/tutorials", 4, List.of("keras"), List.of("Deep Learning"));
        add("LLMs", "Data & AI", "Hugging Face LLM course", "https://huggingface.co/learn/llm-course", 4, List.of("llm", "generative ai", "genai", "prompt engineering", "rag", "langchain", "openai"), List.of("Python", "Spring AI"));
        add("NLP", "Data & AI", "Hugging Face course", "https://huggingface.co/learn", 6, List.of("natural language processing"), List.of("LLMs"));
        add("MLOps", "Data & AI", "ml-ops.org", "https://ml-ops.org/", 4, List.of("mlflow", "model deployment"), List.of("Docker", "Machine Learning"));
        add("Pandas", "Data", "Pandas getting started", "https://pandas.pydata.org/docs/getting_started/index.html", 2, List.of("numpy"), List.of("Python"));
        add("Spark", "Data", "Spark quick start", "https://spark.apache.org/docs/latest/quick-start.html", 4, List.of("apache spark", "pyspark", "databricks"), List.of("Python", "SQL"));
        add("Airflow", "Data", "Airflow docs", "https://airflow.apache.org/docs/", 2, List.of("apache airflow", "etl", "data pipelines"), List.of("Python"));
        add("dbt", "Data", "dbt Learn", "https://learn.getdbt.com/", 2, List.of("data build tool"), List.of("SQL"));
        add("Snowflake", "Data", "Snowflake docs", "https://docs.snowflake.com/en/user-guide-getting-started", 2, List.of(), List.of("SQL"));
        add("BigQuery", "Data", "BigQuery docs", "https://cloud.google.com/bigquery/docs", 2, List.of(), List.of("SQL", "GCP"));
        add("Statistics", "Data", "Khan Academy statistics", "https://www.khanacademy.org/math/statistics-probability", 6, List.of("statistical analysis", "probability", "hypothesis testing"), List.of());
        add("Data Visualization", "Data", "Tableau free training", "https://www.tableau.com/learn/training", 2, List.of("tableau", "power bi", "looker", "dashboards"), List.of("SQL"));
        add("Excel", "Business", "Excel training", "https://support.microsoft.com/office/excel-video-training-9bc05390-e94c-46af-a5b3-d7c22f6990bb", 2, List.of("spreadsheets", "google sheets", "microsoft excel", "ms excel"), List.of());
        add("A/B Testing", "Product", "Trustworthy online experiments (Exp Platform)", "https://experimentguide.com/", 2, List.of("experimentation", "ab testing"), List.of("Statistics"));
        // --- Design & product
        add("Figma", "Design", "Figma Learn", "https://help.figma.com/hc/en-us/categories/360002051613", 2, List.of(), List.of("UI Design", "Prototyping"));
        add("UI Design", "Design", "Material Design 3", "https://m3.material.io/", 4, List.of("visual design", "interface design"), List.of("Figma"));
        add("UX Research", "Design", "Nielsen Norman Group articles", "https://www.nngroup.com/articles/", 4, List.of("user research", "usability testing", "user interviews"), List.of());
        add("Prototyping", "Design", "Figma prototyping", "https://help.figma.com/hc/en-us/articles/360040314193", 1, List.of("wireframing", "wireframes"), List.of("Figma"));
        add("Design Systems", "Design", "Design Systems Handbook", "https://www.designbetter.co/design-systems-handbook", 3, List.of("component library"), List.of("UI Design"));
        add("Product Strategy", "Product", "Atlassian product management guide", "https://www.atlassian.com/agile/product-management", 4, List.of("product management", "product discovery", "product vision"), List.of("Roadmapping"));
        add("Roadmapping", "Product", "Atlassian roadmaps guide", "https://www.atlassian.com/agile/project-management/project-roadmap", 1, List.of("roadmaps", "prioritization", "okrs"), List.of("Product Strategy"));
        add("Agile", "Product", "The Scrum Guide", "https://scrumguides.org/scrum-guide.html", 1, List.of("scrum", "kanban", "jira"), List.of());
        add("Product Analytics", "Product", "Amplitude Academy", "https://academy.amplitude.com/", 2, List.of("mixpanel", "amplitude", "google analytics", "analytics"), List.of("SQL", "A/B Testing"));
        // --- Go-to-market & business
        add("SEO", "Marketing", "Google SEO starter guide", "https://developers.google.com/search/docs/fundamentals/seo-starter-guide", 2, List.of("search engine optimization"), List.of("Content Marketing"));
        add("Content Marketing", "Marketing", "HubSpot Academy", "https://academy.hubspot.com/", 3, List.of("content strategy", "copywriting", "blogging"), List.of("SEO"));
        add("Performance Marketing", "Marketing", "Google Skillshop", "https://skillshop.withgoogle.com/", 3, List.of("google ads", "paid ads", "ppc", "meta ads", "sem"), List.of("Product Analytics"));
        add("Social Media", "Marketing", "Meta Blueprint", "https://www.facebook.com/business/learn", 2, List.of("social media marketing", "community management"), List.of());
        add("Email Marketing", "Marketing", "HubSpot email marketing course", "https://academy.hubspot.com/courses/email-marketing", 1, List.of("lifecycle marketing", "marketing automation"), List.of());
        add("Brand Strategy", "Marketing", "HubSpot branding guide", "https://blog.hubspot.com/marketing/branding", 2, List.of("branding", "positioning"), List.of());
        add("Salesforce", "Sales", "Trailhead", "https://trailhead.salesforce.com/", 3, List.of("crm", "hubspot crm"), List.of());
        add("B2B Sales", "Sales", "HubSpot inbound sales", "https://academy.hubspot.com/courses/inbound-sales", 3, List.of("saas sales", "account executive", "enterprise sales", "pipeline management"), List.of("Negotiation"));
        add("Lead Generation", "Sales", "HubSpot lead generation", "https://academy.hubspot.com/lessons/lead-generation", 2, List.of("prospecting", "outbound", "cold outreach"), List.of("B2B Sales"));
        add("Negotiation", "Business", "Harvard PON negotiation basics", "https://www.pon.harvard.edu/category/daily/negotiation-skills-daily/", 2, List.of(), List.of());
        add("Customer Support", "Customer Success", "Zendesk training", "https://training.zendesk.com/", 2, List.of("customer service", "zendesk", "intercom", "helpdesk"), List.of("Communication"));
        add("Account Management", "Customer Success", "Gainsight Pulse Library", "https://www.gainsight.com/resource/", 2, List.of("customer success", "onboarding", "churn reduction", "retention"), List.of("Customer Support"));
        add("Financial Modeling", "Finance", "CFI free courses", "https://corporatefinanceinstitute.com/collections/free-courses/", 4, List.of("valuation", "forecasting", "fp&a"), List.of("Excel"));
        add("Accounting", "Finance", "AccountingCoach", "https://www.accountingcoach.com/", 4, List.of("bookkeeping", "ifrs", "gaap", "quickbooks"), List.of("Excel"));
        add("Recruiting", "People", "LinkedIn Talent Blog", "https://www.linkedin.com/business/talent/blog", 2, List.of("talent acquisition", "sourcing", "interviewing"), List.of());
        add("HR Operations", "People", "SHRM resources", "https://www.shrm.org/topics-tools", 3, List.of("hris", "payroll", "employee relations", "people operations"), List.of());
        add("Supply Chain", "Operations", "MIT OCW supply chain", "https://ocw.mit.edu/courses/esd-273j-logistics-and-supply-chain-management-fall-2009/", 6, List.of("logistics", "procurement", "inventory management"), List.of());
        add("Project Management", "Operations", "PMI resources", "https://www.pmi.org/learning/library", 3, List.of("pmp", "program management", "delivery management"), List.of("Agile"));
        add("Process Improvement", "Operations", "Lean Six Sigma basics (ASQ)", "https://asq.org/quality-resources/six-sigma", 3, List.of("lean", "six sigma", "process optimization"), List.of());
        // --- Human skills
        add("Communication", "Soft skills", "Coursera: communication skills (free audit)", "https://www.coursera.org/courses?query=communication%20skills", 2, List.of("written communication", "presentation", "public speaking"), List.of());
        add("Leadership", "Soft skills", "MIT Sloan leadership articles", "https://mitsloan.mit.edu/ideas-made-to-matter/leadership", 4, List.of("people management", "mentoring", "team leadership", "coaching"), List.of("Communication"));
        add("Stakeholder Management", "Soft skills", "PMI stakeholder engagement", "https://www.pmi.org/learning/library/stakeholder-management-task-project-success-7736", 2, List.of("cross-functional collaboration", "stakeholders"), List.of("Communication"));
        add("Problem Solving", "Soft skills", "MindTools problem solving", "https://www.mindtools.com/a2j08rt/problem-solving", 2, List.of("analytical thinking", "critical thinking"), List.of());
    }

    private void add(String name, String group, String resourceTitle, String resourceUrl, int weeks, List<String> aliases, List<String> related) {
        var skill = new Skill(name, group, resourceTitle, resourceUrl, weeks, aliases, related);
        byName.put(name, skill);
        var terms = new ArrayList<String>(aliases);
        terms.add(name);
        for (var term : terms) {
            aliasToName.put(key(term), name);
            if (AMBIGUOUS.contains(key(term))) continue;
            patterns.add(Map.entry(Pattern.compile("(?<![\\p{Alnum}+#.])" + Pattern.quote(term.toLowerCase(Locale.ROOT)) + "(?![\\p{Alnum}+#])"), name));
        }
    }

    private static String key(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", " ").trim();
    }

    /** Canonical name for a skill or alias, or a tidied version of the input when unknown. */
    public String canonical(String raw) {
        if (raw == null) return "";
        var trimmed = raw.trim();
        var hit = aliasToName.get(key(trimmed));
        return hit != null ? hit : trimmed;
    }

    public List<String> canonicalAll(Collection<String> raw) {
        var out = new LinkedHashSet<String>();
        for (var r : raw) {
            var c = canonical(r);
            if (!c.isBlank()) out.add(c);
        }
        return List.copyOf(out);
    }

    public Optional<Skill> find(String name) {
        return Optional.ofNullable(byName.get(canonical(name)));
    }

    public Collection<Skill> all() {
        return Collections.unmodifiableCollection(byName.values());
    }

    /** Skills mentioned in free text, ordered by first appearance. */
    public List<String> extract(String text) {
        if (text == null || text.isBlank()) return List.of();
        var lower = text.toLowerCase(Locale.ROOT);
        var found = new TreeMap<Integer, String>();
        for (var entry : patterns) {
            var m = entry.getKey().matcher(lower);
            if (m.find()) found.merge(m.start(), entry.getValue(), (a, b) -> a);
        }
        return List.copyOf(new LinkedHashSet<>(found.values()));
    }

    /** True when the candidate has the skill directly, or 0.5 credit through a related skill. */
    public double credit(String required, Set<String> have) {
        var name = canonical(required);
        if (have.contains(name)) return 1.0;
        var skill = byName.get(name);
        if (skill == null) return 0.0;
        for (var rel : skill.related()) if (have.contains(rel)) return 0.5;
        for (var h : have) {
            var other = byName.get(h);
            if (other != null && other.related().contains(name)) return 0.5;
        }
        return 0.0;
    }
}
