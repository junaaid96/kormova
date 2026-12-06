package dev.kormova.ai;

import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.JobCategory;

import java.util.List;
import java.util.Map;

/** Hand-written content per job family: missions, responsibilities, typical skills and interview prompts. */
public final class RoleLibrary {
    private RoleLibrary() {
    }

    public record Family(String mission, List<String> responsibilities, List<String> skills, List<String> questions) {
    }

    public static final Map<JobCategory, Family> FAMILIES = Map.of(
            JobCategory.ENGINEERING, new Family(
                    "design, build and run reliable software that customers depend on every day",
                    List.of("Design, build and ship features end to end, from API to user interface",
                            "Write clean, well-tested code and review your teammates' pull requests",
                            "Own the reliability, performance and security of the services you build",
                            "Break down ambiguous problems into small, shippable increments",
                            "Collaborate with product and design to shape what we build and why",
                            "Improve our tooling, CI/CD pipeline and developer experience"),
                    List.of("Java", "Spring Boot", "TypeScript", "PostgreSQL", "Docker", "REST APIs", "Testing", "Git"),
                    List.of("Walk me through a system you designed. What trade-offs did you make and what would you change?",
                            "How do you decide what to test, and how do you keep a test suite fast and trustworthy?",
                            "Tell me about a production incident you helped resolve. What did you learn?",
                            "How would you design a rate limiter for a public API?")),
            JobCategory.DATA_AI, new Family(
                    "turn data into decisions and intelligent product features",
                    List.of("Build and maintain reliable data pipelines and models",
                            "Design experiments and translate results into clear recommendations",
                            "Develop, evaluate and deploy machine learning or LLM-powered features",
                            "Partner with product and engineering to define metrics that matter",
                            "Communicate insights to technical and non-technical audiences"),
                    List.of("Python", "SQL", "Machine Learning", "Statistics", "Pandas", "LLMs", "Airflow", "Data Visualization"),
                    List.of("How would you evaluate whether a new ranking model is better than the current one?",
                            "Describe how you would detect and handle data drift in production.",
                            "Explain retrieval-augmented generation and when you would use it over fine-tuning.",
                            "Tell me about an analysis that changed a decision.")),
            JobCategory.DESIGN, new Family(
                    "craft intuitive, accessible experiences that people love to use",
                    List.of("Lead design for features from discovery and research to polished UI",
                            "Create user flows, wireframes, prototypes and high-fidelity designs",
                            "Run usability tests and turn insights into design improvements",
                            "Contribute to and evolve our design system",
                            "Partner closely with engineers to ship pixel-perfect, accessible interfaces"),
                    List.of("Figma", "UI Design", "UX Research", "Prototyping", "Design Systems", "Accessibility"),
                    List.of("Walk me through a project from problem to shipped design. What did research change?",
                            "How do you make sure your designs are accessible?",
                            "Tell me about a time engineering constraints changed your design.",
                            "How do you decide when a component belongs in the design system?")),
            JobCategory.PRODUCT, new Family(
                    "discover what customers need and lead teams to build the right things",
                    List.of("Own the roadmap for your product area and align stakeholders around it",
                            "Talk to customers continuously and turn insights into clear problem statements",
                            "Define success metrics and measure the impact of every launch",
                            "Write crisp specs and make prioritisation trade-offs explicit",
                            "Work daily with engineering and design to ship iteratively"),
                    List.of("Product Strategy", "Roadmapping", "Product Analytics", "A/B Testing", "Agile", "Stakeholder Management", "SQL"),
                    List.of("How do you decide what not to build?",
                            "Tell me about a launch that missed its goal. What did you do next?",
                            "Which metrics would you track for this product, and why?",
                            "How do you handle a senior stakeholder who disagrees with your roadmap?")),
            JobCategory.MARKETING, new Family(
                    "grow our audience and turn attention into loyal customers",
                    List.of("Plan and run multi-channel campaigns that drive qualified pipeline",
                            "Create compelling content and messaging for our target audiences",
                            "Own channel performance and optimise budget based on data",
                            "Run experiments on landing pages, emails and ads",
                            "Report on results and share learnings with the wider team"),
                    List.of("Content Marketing", "SEO", "Performance Marketing", "Product Analytics", "Email Marketing", "Brand Strategy", "Social Media"),
                    List.of("Tell me about a campaign you're proud of. How did you measure success?",
                            "How would you allocate a fixed budget across channels for a new product?",
                            "Describe an experiment that surprised you.",
                            "How do you balance brand building with performance goals?")),
            JobCategory.SALES, new Family(
                    "build relationships and help customers succeed with our product",
                    List.of("Manage the full sales cycle from prospecting to close",
                            "Run discovery calls and tailored product demos",
                            "Build and maintain an accurate pipeline and forecast",
                            "Negotiate commercial terms and close deals",
                            "Share customer feedback with product and marketing"),
                    List.of("B2B Sales", "Salesforce", "Negotiation", "Lead Generation", "Communication", "Stakeholder Management"),
                    List.of("Walk me through how you qualify an opportunity.",
                            "Tell me about a deal you lost and what you learned.",
                            "How do you build a pipeline from scratch in a new territory?",
                            "Sell me this product in two minutes.")),
            JobCategory.CUSTOMER_SUCCESS, new Family(
                    "make every customer successful, happy and loyal",
                    List.of("Onboard new customers and help them reach value quickly",
                            "Be the trusted advisor for a portfolio of accounts",
                            "Spot churn risk early and drive retention and expansion",
                            "Resolve escalations with empathy and urgency",
                            "Turn customer insights into product feedback"),
                    List.of("Account Management", "Customer Support", "Communication", "Salesforce", "Problem Solving"),
                    List.of("Tell me about a customer you turned around.",
                            "How do you prioritise across many accounts?",
                            "Which signals tell you an account is at risk of churning?",
                            "How do you say no to a customer request?")),
            JobCategory.FINANCE, new Family(
                    "keep the business healthy with accurate numbers and sharp analysis",
                    List.of("Own monthly close, reporting and reconciliations",
                            "Build financial models, budgets and forecasts",
                            "Partner with leaders on planning and investment decisions",
                            "Improve financial processes, controls and tooling",
                            "Prepare clear reports for leadership and investors"),
                    List.of("Financial Modeling", "Accounting", "Excel", "SQL", "Data Visualization"),
                    List.of("Walk me through the three financial statements and how they connect.",
                            "How would you build a revenue forecast for a subscription business?",
                            "Tell me about a process you automated.",
                            "How do you explain a variance to a non-finance stakeholder?")),
            JobCategory.PEOPLE, new Family(
                    "attract, grow and support the people who make the company great",
                    List.of("Partner with hiring managers to attract and close great candidates",
                            "Design fair, structured interview processes",
                            "Run people programs: onboarding, performance and development",
                            "Advise managers on employee relations and policies",
                            "Use people data to improve engagement and retention"),
                    List.of("Recruiting", "HR Operations", "Communication", "Stakeholder Management", "Leadership"),
                    List.of("How do you make an interview process fair and consistent?",
                            "Tell me about a difficult employee-relations situation you handled.",
                            "How would you improve our offer-acceptance rate?",
                            "Which people metrics would you report to leadership?")),
            JobCategory.OPERATIONS, new Family(
                    "make the business run smoothly, efficiently and at scale",
                    List.of("Design and improve the processes that keep the company running",
                            "Coordinate cross-functional projects and keep them on track",
                            "Track operational KPIs and act on what they show",
                            "Manage vendors and negotiate contracts",
                            "Automate repetitive work with the right tools"),
                    List.of("Project Management", "Process Improvement", "Supply Chain", "Excel", "Stakeholder Management"),
                    List.of("Tell me about a process you redesigned. What was the impact?",
                            "How do you keep a cross-functional project on schedule?",
                            "Which KPIs would you track for this operation?",
                            "How do you decide what to automate first?")));

    public static final List<String> BEHAVIORAL = List.of(
            "Tell me about a time you disagreed with a teammate. How did you resolve it?",
            "Describe a project that failed or slipped. What did you do and what did you learn?",
            "Tell me about the accomplishment you're most proud of and your specific role in it.",
            "Give an example of when you had to learn something new quickly.",
            "Tell me about a time you received tough feedback. What did you change?",
            "Describe a situation where you had to prioritise competing deadlines.");

    public static String scope(ExperienceLevel level) {
        return switch (level) {
            case ENTRY -> "You'll learn fast alongside experienced teammates, with mentoring and clear goals from day one.";
            case MID -> "You'll own meaningful features independently and help shape how the team works.";
            case SENIOR -> "You'll lead complex projects, raise the bar on quality and mentor others.";
            case LEAD -> "You'll set technical and strategic direction across teams and grow the people around you.";
        };
    }
}
