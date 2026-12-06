package dev.kormova.seed;

import dev.kormova.ai.JobWriterService;
import dev.kormova.alert.JobAlert;
import dev.kormova.alert.JobAlertRepository;
import dev.kormova.application.*;
import dev.kormova.common.Slugs;
import dev.kormova.company.Company;
import dev.kormova.company.CompanyRepository;
import dev.kormova.interview.Interview;
import dev.kormova.interview.InterviewRepository;
import dev.kormova.job.*;
import dev.kormova.messaging.Message;
import dev.kormova.messaging.MessageRepository;
import dev.kormova.notification.Notification;
import dev.kormova.notification.NotificationRepository;
import dev.kormova.profile.*;
import dev.kormova.storage.FileStorage;
import dev.kormova.user.Role;
import dev.kormova.user.User;
import dev.kormova.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static dev.kormova.job.EmploymentType.*;
import static dev.kormova.job.ExperienceLevel.*;
import static dev.kormova.job.JobCategory.*;
import static dev.kormova.job.WorkMode.*;

/**
 * Seeds a realistic marketplace on first start (idempotent: skipped when users exist): companies, ~40 jobs,
 * candidates with profiles, applications across the whole pipeline, interviews, messages, alerts and reports,
 * plus one-click demo accounts for each role.
 */
@Component
@Order(0)
@ConditionalOnProperty(prefix = "kormova.seed", name = "enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    public static final String CANDIDATE_EMAIL = "candidate@kormova.dev";
    public static final String EMPLOYER_EMAIL = "employer@kormova.dev";
    public static final String ADMIN_EMAIL = "admin@kormova.dev";

    private final UserRepository users;
    private final CompanyRepository companies;
    private final CandidateProfileRepository profiles;
    private final ExperienceRepository experiences;
    private final EducationRepository educations;
    private final ResumeRepository resumes;
    private final JobRepository jobs;
    private final SavedJobRepository saved;
    private final JobAlertRepository alerts;
    private final ApplicationRepository applications;
    private final ApplicationEventRepository appEvents;
    private final InterviewRepository interviews;
    private final MessageRepository messages;
    private final NotificationRepository notifications;
    private final JobReportRepository reports;
    private final JobWriterService writer;
    private final FileStorage storage;
    private final PasswordEncoder encoder;
    private final Random random = new Random(42);
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);

    public DemoDataSeeder(UserRepository users, CompanyRepository companies, CandidateProfileRepository profiles,
                          ExperienceRepository experiences, EducationRepository educations, ResumeRepository resumes,
                          JobRepository jobs, SavedJobRepository saved, JobAlertRepository alerts,
                          ApplicationRepository applications, ApplicationEventRepository appEvents,
                          InterviewRepository interviews, MessageRepository messages, NotificationRepository notifications,
                          JobReportRepository reports, JobWriterService writer, FileStorage storage, PasswordEncoder encoder) {
        this.users = users;
        this.companies = companies;
        this.profiles = profiles;
        this.experiences = experiences;
        this.educations = educations;
        this.resumes = resumes;
        this.jobs = jobs;
        this.saved = saved;
        this.alerts = alerts;
        this.applications = applications;
        this.appEvents = appEvents;
        this.interviews = interviews;
        this.messages = messages;
        this.notifications = notifications;
        this.reports = reports;
        this.writer = writer;
        this.storage = storage;
        this.encoder = encoder;
    }

    record CompanySeed(String name, String tagline, String industry, String size, String hq, int founded, String color,
                       String perks, boolean verified, String description) {
    }

    record JobSeed(String title, int company, JobCategory category, EmploymentType type, WorkMode mode, ExperienceLevel level,
                   String location, Integer min, Integer max, String skills, boolean featured, int daysAgo) {
    }

    record PersonSeed(String name, String email, String headline, String location, int years, String skills,
                      WorkMode mode, Integer salary, String desiredTitle, String lastTitle, String lastCompany, String summary) {
    }

    static final List<CompanySeed> COMPANIES = List.of(
            new CompanySeed("Nimbus Labs", "Cloud tooling that developers actually enjoy.", "Developer Tools", "51-200", "Dhaka, Bangladesh", 2018, "#4f46e5",
                    "Remote-friendly,Learning budget,Health insurance,Equity", true,
                    "Nimbus Labs builds observability and deployment tooling used by 4,000+ engineering teams. We are a product-led, remote-first company with hubs in Dhaka and Berlin."),
            new CompanySeed("Bloom Health", "Making quality care accessible to every family.", "Healthcare", "201-500", "Singapore", 2016, "#059669",
                    "Health insurance,Parental leave,Wellness stipend,Hybrid", true,
                    "Bloom Health runs a telemedicine platform serving 2 million patients across South and Southeast Asia, with doctors, nurses and engineers building together."),
            new CompanySeed("Paylane", "Payments infrastructure for emerging markets.", "Fintech", "201-500", "London, UK", 2015, "#0ea5e9",
                    "Equity,Learning budget,Remote-friendly,Gym membership", true,
                    "Paylane processes billions in payments every year for merchants in 30 countries. Reliability, security and simplicity are at the heart of everything we ship."),
            new CompanySeed("Verdant Energy", "Clean power, measured and managed.", "Climate Tech", "51-200", "Berlin, Germany", 2019, "#16a34a",
                    "Climate impact,Hybrid,Bike leasing,Learning budget", true,
                    "Verdant Energy helps utilities and factories forecast and optimise renewable energy with real-time data and machine learning."),
            new CompanySeed("Craftly Studio", "Design that ships.", "Design Agency", "11-50", "Dhaka, Bangladesh", 2020, "#db2777",
                    "Flexible hours,Creative budget,Remote-friendly", true,
                    "Craftly is a product design studio partnering with startups on brand, web and mobile experiences, from first sketch to launch."),
            new CompanySeed("Orbit Commerce", "Everything a modern shop needs.", "E-commerce", "501-1000", "Bangalore, India", 2014, "#f59e0b",
                    "Health insurance,Meal allowance,Equity,Hybrid", true,
                    "Orbit powers online storefronts, logistics and marketing for 60,000 merchants. Our teams own their services end to end."),
            new CompanySeed("Lumen Learning", "Learning that adapts to every student.", "EdTech", "51-200", "Toronto, Canada", 2017, "#8b5cf6",
                    "Remote-friendly,Learning budget,Four-day summer weeks", false,
                    "Lumen Learning builds adaptive courses and tutoring tools used by schools and universities in 12 countries."),
            new CompanySeed("Harbor Logistics", "Smarter freight, fewer empty miles.", "Logistics", "201-500", "Rotterdam, Netherlands", 2012, "#0f766e",
                    "Hybrid,Pension plan,Commuter support", false,
                    "Harbor Logistics connects shippers and carriers with route optimisation and live tracking across Europe."));

    static final List<JobSeed> JOBS = List.of(
            new JobSeed("Senior Backend Engineer (Java)", 0, ENGINEERING, FULL_TIME, REMOTE, SENIOR, "Remote (UTC+0 to UTC+8)", 4500, 6500, "Java,Spring Boot,PostgreSQL,Kafka,Docker,AWS", true, 2),
            new JobSeed("Frontend Engineer (Angular)", 0, ENGINEERING, FULL_TIME, HYBRID, MID, "Dhaka, Bangladesh", 2200, 3200, "Angular,TypeScript,RxJS,Tailwind CSS,Testing", true, 3),
            new JobSeed("Site Reliability Engineer", 0, ENGINEERING, FULL_TIME, REMOTE, SENIOR, "Remote (Europe/Asia)", 5000, 7000, "Kubernetes,Terraform,AWS,Prometheus,Linux,Go", false, 6),
            new JobSeed("Developer Advocate", 0, MARKETING, FULL_TIME, REMOTE, MID, "Remote", 3000, 4200, "Technical writing,Public speaking,JavaScript,Content marketing", false, 9),
            new JobSeed("Junior Software Engineer", 0, ENGINEERING, FULL_TIME, ONSITE, ENTRY, "Dhaka, Bangladesh", 900, 1300, "Java,Git,SQL,REST APIs", false, 1),
            new JobSeed("Full-Stack Engineer (Spring + Angular)", 0, ENGINEERING, FULL_TIME, HYBRID, MID, "Dhaka, Bangladesh", 2500, 3600, "Java,Spring Boot,Angular,TypeScript,PostgreSQL", true, 4),
            new JobSeed("Product Designer", 1, DESIGN, FULL_TIME, HYBRID, MID, "Singapore", 4800, 6500, "Figma,User research,Prototyping,Design systems", true, 5),
            new JobSeed("Machine Learning Engineer", 1, DATA_AI, FULL_TIME, HYBRID, SENIOR, "Singapore", 7500, 10000, "Python,PyTorch,MLOps,SQL,AWS", true, 7),
            new JobSeed("Mobile Engineer (React Native)", 1, ENGINEERING, FULL_TIME, REMOTE, MID, "Remote (APAC)", 3800, 5200, "React Native,TypeScript,iOS,Android", false, 11),
            new JobSeed("Customer Support Specialist", 1, CUSTOMER_SUCCESS, FULL_TIME, ONSITE, ENTRY, "Singapore", 2400, 3000, "Customer support,Zendesk,Communication,Empathy", false, 2),
            new JobSeed("Head of People", 1, PEOPLE, FULL_TIME, HYBRID, LEAD, "Singapore", 9000, 12000, "Talent acquisition,People operations,Employee relations,HR analytics", false, 14),
            new JobSeed("Data Analyst", 1, DATA_AI, CONTRACT, REMOTE, MID, "Remote", 3000, 4000, "SQL,Python,Tableau,Statistics", false, 8),
            new JobSeed("Staff Software Engineer, Payments", 2, ENGINEERING, FULL_TIME, HYBRID, LEAD, "London, UK", 9000, 12500, "Java,Kotlin,Distributed systems,PostgreSQL,Kafka", true, 3),
            new JobSeed("Security Engineer", 2, ENGINEERING, FULL_TIME, REMOTE, SENIOR, "Remote (Europe)", 7000, 9000, "Application security,Cloud security,Python,AWS", false, 10),
            new JobSeed("Financial Analyst", 2, FINANCE, FULL_TIME, ONSITE, MID, "London, UK", 4500, 5800, "Financial modeling,Excel,SQL,Forecasting", false, 6),
            new JobSeed("Senior Product Manager, Merchant", 2, PRODUCT, FULL_TIME, HYBRID, SENIOR, "London, UK", 8000, 10500, "Product strategy,Roadmapping,Analytics,User research", true, 4),
            new JobSeed("Account Executive", 2, SALES, FULL_TIME, HYBRID, MID, "Lagos, Nigeria", 2500, 4500, "B2B sales,Salesforce,Negotiation,Lead generation", false, 12),
            new JobSeed("Compliance Analyst", 2, FINANCE, FULL_TIME, ONSITE, ENTRY, "London, UK", 3200, 3900, "Compliance,Risk management,Excel,Communication", false, 15),
            new JobSeed("Data Engineer", 3, DATA_AI, FULL_TIME, HYBRID, MID, "Berlin, Germany", 5200, 6800, "Python,Apache Spark,Airflow,SQL,Kafka", true, 2),
            new JobSeed("Energy Data Scientist", 3, DATA_AI, FULL_TIME, REMOTE, SENIOR, "Remote (EU)", 6500, 8500, "Python,Machine learning,Time series,SQL", false, 5),
            new JobSeed("Backend Engineer (Go)", 3, ENGINEERING, FULL_TIME, HYBRID, MID, "Berlin, Germany", 5000, 6500, "Go,PostgreSQL,gRPC,Kubernetes", false, 13),
            new JobSeed("Operations Manager", 3, OPERATIONS, FULL_TIME, ONSITE, SENIOR, "Hamburg, Germany", 5500, 7000, "Operations management,Process improvement,Project management", false, 9),
            new JobSeed("UX Researcher", 4, DESIGN, PART_TIME, REMOTE, MID, "Remote", 1500, 2200, "User research,Usability testing,Figma,Interviewing", false, 3),
            new JobSeed("Brand Designer", 4, DESIGN, FULL_TIME, HYBRID, MID, "Dhaka, Bangladesh", 1400, 2000, "Branding,Adobe Illustrator,Typography,Figma", false, 6),
            new JobSeed("Design Intern", 4, DESIGN, INTERNSHIP, ONSITE, ENTRY, "Dhaka, Bangladesh", 300, 450, "Figma,Visual design,Prototyping", false, 1),
            new JobSeed("Webflow Developer", 4, ENGINEERING, CONTRACT, REMOTE, MID, "Remote", 1800, 2600, "Webflow,HTML,CSS,JavaScript", false, 10),
            new JobSeed("Senior Frontend Engineer (React)", 5, ENGINEERING, FULL_TIME, HYBRID, SENIOR, "Bangalore, India", 4000, 5500, "React,TypeScript,Next.js,GraphQL,Testing", true, 2),
            new JobSeed("Performance Marketing Manager", 5, MARKETING, FULL_TIME, HYBRID, SENIOR, "Bangalore, India", 3000, 4200, "Google Ads,SEO,Analytics,A/B testing", false, 7),
            new JobSeed("Customer Success Manager", 5, CUSTOMER_SUCCESS, FULL_TIME, REMOTE, MID, "Remote (India)", 2000, 2800, "Customer success,Account management,CRM,Communication", false, 4),
            new JobSeed("Platform Engineer", 5, ENGINEERING, FULL_TIME, REMOTE, SENIOR, "Remote (APAC)", 4200, 6000, "Kubernetes,Docker,CI/CD,Terraform,AWS", false, 8),
            new JobSeed("Supply Chain Analyst", 5, OPERATIONS, FULL_TIME, ONSITE, ENTRY, "Bangalore, India", 1000, 1500, "Excel,SQL,Supply chain,Data analysis", false, 16),
            new JobSeed("Recruiter (Tech)", 5, PEOPLE, CONTRACT, REMOTE, MID, "Remote", 1800, 2500, "Talent acquisition,Sourcing,Interviewing,LinkedIn Recruiter", false, 11),
            new JobSeed("Learning Experience Designer", 6, DESIGN, FULL_TIME, REMOTE, MID, "Remote (Americas)", 5000, 6500, "Instructional design,Figma,User research", false, 3),
            new JobSeed("Python Backend Developer", 6, ENGINEERING, FULL_TIME, REMOTE, MID, "Remote", 5500, 7200, "Python,Django,PostgreSQL,REST APIs,Docker", false, 5),
            new JobSeed("Growth Product Manager", 6, PRODUCT, FULL_TIME, HYBRID, MID, "Toronto, Canada", 6500, 8200, "Product strategy,Experimentation,Analytics,SQL", false, 9),
            new JobSeed("Sales Development Representative", 7, SALES, FULL_TIME, ONSITE, ENTRY, "Rotterdam, Netherlands", 2800, 3400, "Lead generation,Salesforce,Communication,Negotiation", false, 4),
            new JobSeed("Route Optimisation Engineer", 7, DATA_AI, FULL_TIME, HYBRID, SENIOR, "Rotterdam, Netherlands", 6500, 8000, "Python,Optimization,SQL,Machine learning", false, 6),
            new JobSeed("QA Automation Engineer", 7, ENGINEERING, FULL_TIME, HYBRID, MID, "Rotterdam, Netherlands", 4200, 5200, "Playwright,Testing,TypeScript,CI/CD", false, 12),
            new JobSeed("Finance Manager", 7, FINANCE, FULL_TIME, ONSITE, SENIOR, "Rotterdam, Netherlands", 6000, 7500, "Financial modeling,Accounting,Excel,Forecasting", false, 20),
            new JobSeed("Office Coordinator", 7, OPERATIONS, PART_TIME, ONSITE, ENTRY, "Rotterdam, Netherlands", null, null, "Communication,Project management,Excel", false, 5));

    static final List<PersonSeed> CANDIDATES = List.of(
            new PersonSeed("Ayesha Rahman", CANDIDATE_EMAIL, "Full-stack engineer · Java & Angular", "Dhaka, Bangladesh", 4,
                    "Java,Spring Boot,Angular,TypeScript,PostgreSQL,Docker,Git,REST APIs", HYBRID, 3000, "Full-Stack Engineer", "Software Engineer", "Brainstation Digital",
                    "Full-stack engineer who enjoys turning messy business workflows into fast, accessible web apps. Four years shipping Spring Boot APIs and Angular frontends for fintech and logistics clients."),
            new PersonSeed("Rafiq Hasan", "rafiq@kormova.dev", "Backend engineer · distributed systems", "Chattogram, Bangladesh", 7,
                    "Java,Kotlin,Spring Boot,Kafka,PostgreSQL,Kubernetes,AWS", REMOTE, 6000, "Senior Backend Engineer", "Senior Software Engineer", "Pathao",
                    "Backend engineer focused on high-throughput event-driven systems. Led the migration of a ride-matching service to Kafka, cutting p99 latency by 40%."),
            new PersonSeed("Priya Nair", "priya@kormova.dev", "Product designer · design systems", "Bangalore, India", 5,
                    "Figma,User research,Prototyping,Design systems,Usability testing", HYBRID, 5000, "Senior Product Designer", "Product Designer", "Swiggy",
                    "Product designer who loves research-driven design. Built a design system used by 40 designers and shipped checkout improvements that lifted conversion by 6%."),
            new PersonSeed("Lukas Weber", "lukas@kormova.dev", "Data engineer · streaming & ML pipelines", "Berlin, Germany", 6,
                    "Python,Apache Spark,Airflow,SQL,Kafka,AWS,Machine learning", HYBRID, 6500, "Senior Data Engineer", "Data Engineer", "Zalando",
                    "Data engineer building reliable batch and streaming pipelines. Passionate about data quality and enabling ML teams."),
            new PersonSeed("Mei Tan", "mei@kormova.dev", "ML engineer · NLP", "Singapore", 4,
                    "Python,PyTorch,Machine learning,SQL,MLOps,Docker", REMOTE, 8000, "Machine Learning Engineer", "ML Engineer", "Grab",
                    "Machine learning engineer working on NLP models in production, from labelling pipelines to monitoring drift."),
            new PersonSeed("Tanvir Ahmed", "tanvir@kormova.dev", "Frontend developer · Angular", "Dhaka, Bangladesh", 2,
                    "Angular,TypeScript,RxJS,HTML,CSS,Tailwind CSS", ONSITE, 1800, "Frontend Engineer", "Frontend Developer", "Selise",
                    "Frontend developer who cares about performance and accessibility. Rebuilt a dashboard in Angular signals and halved its load time."),
            new PersonSeed("Sofia Martins", "sofia@kormova.dev", "Product manager · fintech", "Lisbon, Portugal", 8,
                    "Product strategy,Roadmapping,Analytics,User research,SQL", HYBRID, 9500, "Senior Product Manager", "Product Manager", "Revolut",
                    "Product manager with 8 years in payments. Launched merchant onboarding flows in 12 markets."),
            new PersonSeed("Daniel Okafor", "daniel@kormova.dev", "Sales & partnerships", "Lagos, Nigeria", 3,
                    "B2B sales,Salesforce,Negotiation,Lead generation,Communication", HYBRID, 3500, "Account Executive", "Sales Executive", "Flutterwave",
                    "Consultative seller who exceeded quota 6 quarters in a row by building trusted relationships with SMB merchants."),
            new PersonSeed("Nusrat Jahan", "nusrat@kormova.dev", "QA engineer · test automation", "Dhaka, Bangladesh", 3,
                    "Playwright,Testing,TypeScript,CI/CD,Java", REMOTE, 2500, "QA Automation Engineer", "SQA Engineer", "Enosis Solutions",
                    "QA engineer automating end-to-end and API tests; grew coverage from 20% to 85% and cut release regressions."),
            new PersonSeed("Arjun Mehta", "arjun@kormova.dev", "Junior developer · eager learner", "Pune, India", 0,
                    "Java,SQL,Git,HTML,CSS", ONSITE, 900, "Junior Software Engineer", "Intern", "Infosys",
                    "Computer science graduate who built three full-stack side projects and loves learning new tools."),
            new PersonSeed("Emma Clarke", "emma@kormova.dev", "Customer success lead", "Manchester, UK", 6,
                    "Customer success,Account management,CRM,Communication,Zendesk", REMOTE, 4500, "Customer Success Manager", "Customer Success Lead", "Intercom",
                    "Customer success lead who reduced churn by 18% through proactive onboarding and health scoring."),
            new PersonSeed("Kenji Sato", "kenji@kormova.dev", "Platform engineer · Kubernetes", "Tokyo, Japan", 9,
                    "Kubernetes,Terraform,AWS,Go,Prometheus,Linux,Docker,CI/CD", REMOTE, 7500, "Staff Platform Engineer", "Senior SRE", "Mercari",
                    "Platform engineer running large Kubernetes fleets; built self-service deploys used by 300 engineers."));

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        var companyList = COMPANIES.stream().map(this::company).toList();
        var admin = user("Kormova Admin", ADMIN_EMAIL, "Admin@12345", Role.ADMIN, null, "Trust & safety", "Dhaka, Bangladesh");
        var employers = new ArrayList<User>();
        employers.add(user("Junaid Islam", EMPLOYER_EMAIL, "Employer@123", Role.EMPLOYER, companyList.getFirst(), "Head of Talent at Nimbus Labs", "Dhaka, Bangladesh"));
        String[][] recruiters = {{"Grace Lim", "Talent Partner"}, {"Oliver Bennett", "Engineering Manager"}, {"Anna Schmidt", "Recruiting Lead"},
                {"Farhan Kabir", "Studio Director"}, {"Rohan Gupta", "Talent Acquisition"}, {"Chloe Martin", "People Partner"}, {"Pieter de Vries", "HR Manager"}};
        for (int i = 1; i < companyList.size(); i++) {
            var c = companyList.get(i);
            var r = recruiters[i - 1];
            employers.add(user(r[0], Slugs.of(r[0]).replace("-", ".") + "@" + c.getSlug() + ".example", "Employer@123", Role.EMPLOYER, c,
                    r[1] + " at " + c.getName(), c.getHeadquarters()));
        }
        var jobList = new ArrayList<Job>();
        for (var seed : JOBS) jobList.add(job(seed, companyList.get(seed.company()), employers.get(seed.company())));
        pendingJobs(companyList, employers);

        var candidates = CANDIDATES.stream().map(this::candidate).toList();
        pipeline(candidates, jobList, employers);
        candidateExtras(candidates.getFirst(), jobList);
        reports.save(report(jobList.get(39), candidates.get(7).getId(), "Misleading information", "Salary isn't listed and the role description is very thin."));
        reports.save(report(jobList.get(25), candidates.get(9).getId(), "Possible scam", "Asked me to pay for a training course before the interview."));
        notify(admin.getId(), "MODERATION", "3 jobs are waiting for review", "Includes an automated inclusivity pre-screen.", "/admin/moderation");
        log.info("Seeded demo data: {} companies, {} jobs, {} candidates, {} applications", companyList.size(), jobs.count(), candidates.size(), applications.count());
    }

    private Company company(CompanySeed s) {
        var c = new Company();
        c.setName(s.name());
        c.setSlug(Slugs.of(s.name()));
        c.setTagline(s.tagline());
        c.setIndustry(s.industry());
        c.setSizeRange(s.size());
        c.setHeadquarters(s.hq());
        c.setFoundedYear(s.founded());
        c.setBrandColor(s.color());
        c.setPerks(s.perks());
        c.setVerified(s.verified());
        c.setDescription(s.description());
        c.setWebsite("https://" + Slugs.of(s.name()).replace("-", "") + ".example");
        c.setCreatedAt(now.minus(200 + random.nextInt(300), ChronoUnit.DAYS));
        return companies.save(c);
    }

    private User user(String name, String email, String password, Role role, Company company, String headline, String location) {
        var u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setCompany(company);
        u.setHeadline(headline);
        u.setLocation(location);
        u.setAvatarColor(List.of("#6366f1", "#0ea5e9", "#10b981", "#f59e0b", "#ef4444", "#8b5cf6", "#ec4899", "#14b8a6").get(Math.floorMod(email.hashCode(), 8)));
        u.setCreatedAt(now.minus(30 + random.nextInt(120), ChronoUnit.DAYS));
        u.setLastLoginAt(now.minus(random.nextInt(72), ChronoUnit.HOURS));
        return users.save(u);
    }

    private Job job(JobSeed s, Company company, User poster) {
        var draft = writer.templateOnly(new JobWriterService.WriteRequest(s.title(), s.category(), s.level(), s.type(), s.mode(),
                s.location(), List.of(s.skills().split(",")), company.getName(), null));
        var j = new Job();
        j.setCompany(company);
        j.setPostedBy(poster);
        j.setTitle(s.title());
        j.setSlug(Slugs.of(s.title() + " " + company.getName()));
        j.setSummary(draft.summary());
        j.setDescription(draft.description() + "\n\n" + company.getDescription());
        j.setResponsibilities(draft.responsibilities());
        j.setRequirements(draft.requirements());
        j.setBenefits(draft.benefits());
        j.setSkills(s.skills());
        j.setCategory(s.category());
        j.setEmploymentType(s.type());
        j.setWorkMode(s.mode());
        j.setExperienceLevel(s.level());
        j.setLocation(s.location());
        j.setSalaryMin(s.min());
        j.setSalaryMax(s.max());
        j.setOpenings(1 + random.nextInt(3));
        j.setFeatured(s.featured());
        j.setViewCount(40 + random.nextInt(900));
        var created = now.minus(s.daysAgo(), ChronoUnit.DAYS).minus(random.nextInt(8), ChronoUnit.HOURS);
        j.setCreatedAt(created);
        j.setUpdatedAt(created);
        j.setStatus(JobStatus.PUBLISHED);
        j.setPublishedAt(created);
        j.setExpiresAt(LocalDate.ofInstant(created, ZoneOffset.UTC).plusDays(JobService.DEFAULT_LIFETIME_DAYS));
        return jobs.save(j);
    }

    private void pendingJobs(List<Company> companyList, List<User> employers) {
        var lumen = companyList.get(6);
        var harbor = companyList.get(7);
        var a = job(new JobSeed("Rockstar Sales Ninja", 6, SALES, FULL_TIME, ONSITE, ENTRY, "Toronto, Canada", null, null, "B2B sales,Lead generation,Communication", false, 0), lumen, employers.get(6));
        a.setDescription("We want a young, energetic salesman who can dominate the market. He should be a digital native and work hard, play hard in our fast-paced, ninja culture.");
        a.setSlug("rockstar-sales-ninja-lumen-learning");
        var b = job(new JobSeed("Curriculum Content Writer", 6, MARKETING, CONTRACT, REMOTE, MID, "Remote", 3000, 3800, "Content marketing,Technical writing,SEO", false, 0), lumen, employers.get(6));
        var c = job(new JobSeed("Warehouse Shift Supervisor", 7, OPERATIONS, FULL_TIME, ONSITE, MID, "Rotterdam, Netherlands", 3200, 3900, "Operations management,Communication,Excel", false, 0), harbor, employers.get(7));
        for (var j : List.of(a, b, c)) {
            j.setStatus(JobStatus.PENDING_REVIEW);
            j.setPublishedAt(null);
            j.setFeatured(false);
            j.setViewCount(0);
        }
        var draft = job(new JobSeed("Engineering Manager", 0, ENGINEERING, FULL_TIME, HYBRID, LEAD, "Dhaka, Bangladesh", 5000, 7000, "Leadership,Java,System design,Mentoring", false, 0), companyList.getFirst(), employers.getFirst());
        draft.setStatus(JobStatus.DRAFT);
        draft.setPublishedAt(null);
        draft.setViewCount(0);
    }

    private User candidate(PersonSeed s) {
        var password = CANDIDATE_EMAIL.equals(s.email()) ? "Candidate@123" : "Candidate@123";
        var u = user(s.name(), s.email(), password, Role.CANDIDATE, null, s.headline(), s.location());
        var p = new CandidateProfile();
        p.setUser(u);
        p.setSummary(s.summary());
        p.setYearsExperience(s.years());
        p.setExperienceLevel(ExperienceLevel.fromYears(s.years()));
        p.setSkills(s.skills());
        p.setDesiredTitle(s.desiredTitle());
        p.setDesiredSalary(s.salary());
        p.setPreferredWorkMode(s.mode());
        p.setOpenToWork(true);
        p.setLinkedinUrl("https://www.linkedin.com/in/" + Slugs.of(s.name()));
        if (s.skills().contains("Java") || s.skills().contains("Python") || s.skills().contains("Angular")) p.setGithubUrl("https://github.com/" + Slugs.of(s.name()).replace("-", ""));
        profiles.save(p);
        var e1 = new Experience();
        e1.setUserId(u.getId());
        e1.setTitle(s.lastTitle());
        e1.setCompany(s.lastCompany());
        e1.setStartDate(LocalDate.now().minusYears(Math.max(1, Math.min(s.years(), 3))));
        e1.setCurrent(true);
        e1.setDescription(s.summary().substring(s.summary().indexOf('.') + 1).trim());
        e1.setSortOrder(0);
        experiences.save(e1);
        if (s.years() > 3) {
            var e2 = new Experience();
            e2.setUserId(u.getId());
            e2.setTitle(s.lastTitle().replace("Senior ", "").replace("Lead", "Specialist"));
            e2.setCompany(List.of("Tiger IT", "Samsung R&D", "Accenture", "Booking.com", "Agoda").get(Math.floorMod(s.name().hashCode(), 5)));
            e2.setStartDate(LocalDate.now().minusYears(s.years()));
            e2.setEndDate(LocalDate.now().minusYears(3));
            e2.setDescription("Delivered features end to end and mentored newer teammates.");
            e2.setSortOrder(1);
            experiences.save(e2);
        }
        var ed = new Education();
        ed.setUserId(u.getId());
        ed.setSchool(List.of("BUET", "University of Dhaka", "NUS", "TU Munich", "IIT Bombay", "University of Lagos").get(Math.floorMod(s.email().hashCode(), 6)));
        ed.setDegree("B.Sc.");
        ed.setField(s.skills().contains("Figma") ? "Industrial Design" : s.skills().contains("sales") || s.skills().contains("Sales") ? "Business Administration" : "Computer Science");
        ed.setEndYear(LocalDate.now().getYear() - Math.max(0, s.years()) - 1);
        ed.setStartYear(ed.getEndYear() - 4);
        educations.save(ed);
        var resumeText = resumeText(s);
        var r = new Resume();
        r.setUserId(u.getId());
        r.setFileName(Slugs.of(s.name()) + "-resume.txt");
        r.setContentType("text/plain");
        var bytes = resumeText.getBytes(StandardCharsets.UTF_8);
        r.setSizeBytes(bytes.length);
        r.setStorageKey(storage.store(bytes, "txt"));
        r.setExtractedText(resumeText);
        r.setDefaultResume(true);
        resumes.save(r);
        return u;
    }

    static String resumeText(PersonSeed s) {
        return s.name() + "\n" + s.headline() + "\n" + s.email() + " | +880 1700-000000 | " + s.location()
                + "\nlinkedin.com/in/" + Slugs.of(s.name()) + "\n\nSUMMARY\n" + s.summary()
                + "\n\nSKILLS\n" + s.skills().replace(",", ", ")
                + "\n\nEXPERIENCE\n" + s.lastTitle() + " - " + s.lastCompany() + " (" + (LocalDate.now().getYear() - Math.max(1, Math.min(s.years(), 3))) + " - Present)\n"
                + "- " + s.summary().substring(s.summary().indexOf('.') + 1).trim()
                + "\n\nEDUCATION\nB.Sc. in Computer Science, " + (LocalDate.now().getYear() - s.years() - 1) + "\n";
    }

    private void pipeline(List<User> candidates, List<Job> jobList, List<User> employers) {
        // (candidateIdx, jobIdx, stage, daysAgo)
        int[][] plan = {
                {0, 0, 2, 9}, {0, 5, 1, 5}, {0, 1, 0, 2}, {0, 26, 5, 14}, {0, 33, 0, 3},
                {1, 0, 3, 12}, {1, 12, 2, 8}, {1, 2, 1, 4}, {1, 20, 0, 1},
                {2, 6, 2, 6}, {2, 22, 0, 2}, {2, 32, 1, 3},
                {3, 18, 4, 18}, {3, 19, 1, 4}, {4, 7, 2, 7}, {4, 11, 0, 3},
                {5, 1, 1, 3}, {5, 5, 0, 2}, {5, 4, 5, 10}, {6, 15, 3, 9}, {6, 34, 1, 5},
                {7, 16, 1, 6}, {7, 35, 0, 2}, {8, 37, 2, 5}, {8, 0, 5, 11}, {9, 4, 1, 1},
                {10, 28, 2, 4}, {10, 9, 0, 2}, {11, 2, 2, 5}, {11, 29, 0, 2}, {11, 0, 1, 6}};
        var stages = ApplicationStage.values();
        var notes = List.of("Strong portfolio, invite to a call.", "Great communication; check salary expectations.",
                "Solid fundamentals, maybe junior for this role.", "Excellent system design answers.");
        for (var row : plan) {
            var cand = candidates.get(row[0]);
            var job = jobList.get(row[1]);
            var target = stages[row[2]];
            var created = now.minus(row[3], ChronoUnit.DAYS).minus(random.nextInt(10), ChronoUnit.HOURS);
            var a = new Application();
            a.setJob(job);
            a.setCandidate(cand);
            a.setResume(resumes.findByUserIdOrderByUploadedAtDesc(cand.getId()).stream().findFirst().orElse(null));
            a.setCoverLetter("Hi team, I'm excited about the " + job.getTitle() + " role and believe my experience is a great fit.");
            a.setMatchScore(45 + random.nextInt(50));
            a.setCreatedAt(created);
            a.setStage(target);
            if (target != ApplicationStage.APPLIED) {
                a.setRating(2 + random.nextInt(4));
                a.setEmployerNotes(notes.get(random.nextInt(notes.size())));
            }
            var poster = employers.get(JOBS.get(row[1]).company());
            var changed = created;
            var path = switch (target) {
                case APPLIED -> List.<ApplicationStage>of();
                case SCREENING -> List.of(ApplicationStage.SCREENING);
                case INTERVIEW -> List.of(ApplicationStage.SCREENING, ApplicationStage.INTERVIEW);
                case OFFER -> List.of(ApplicationStage.SCREENING, ApplicationStage.INTERVIEW, ApplicationStage.OFFER);
                case HIRED -> List.of(ApplicationStage.SCREENING, ApplicationStage.INTERVIEW, ApplicationStage.OFFER, ApplicationStage.HIRED);
                case REJECTED -> List.of(ApplicationStage.SCREENING, ApplicationStage.REJECTED);
                case WITHDRAWN -> List.of(ApplicationStage.WITHDRAWN);
            };
            a.setStageChangedAt(changed);
            a.setUpdatedAt(changed);
            applications.save(a);
            var ev0 = new ApplicationEvent(a.getId(), null, ApplicationStage.APPLIED, cand.getId(), "Applied");
            ev0.setCreatedAt(created);
            appEvents.save(ev0);
            var from = ApplicationStage.APPLIED;
            for (var st : path) {
                changed = changed.plus(1 + random.nextInt(2), ChronoUnit.DAYS);
                if (changed.isAfter(now)) changed = now.minus(1, ChronoUnit.HOURS);
                var ev = new ApplicationEvent(a.getId(), from, st, st == ApplicationStage.WITHDRAWN ? cand.getId() : poster.getId(), null);
                ev.setCreatedAt(changed);
                appEvents.save(ev);
                from = st;
            }
            a.setStageChangedAt(changed);
            a.setUpdatedAt(changed);
            if (target == ApplicationStage.INTERVIEW || target == ApplicationStage.OFFER) {
                var iv = new Interview();
                iv.setApplication(a);
                iv.setTitle((target == ApplicationStage.OFFER ? "Final interview" : "Technical interview") + ": " + job.getTitle());
                iv.setScheduledAt(target == ApplicationStage.OFFER ? changed.minus(1, ChronoUnit.DAYS) : now.plus(1 + random.nextInt(5), ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS).plus(4, ChronoUnit.HOURS));
                iv.setDurationMinutes(target == ApplicationStage.OFFER ? 60 : 45);
                iv.setMode(Interview.Mode.VIDEO);
                iv.setLocation("https://meet.example.com/" + Slugs.of(job.getCompany().getName()) + "-" + a.getId());
                iv.setNotes("We'll discuss your recent projects and do a short live exercise.");
                iv.setStatus(target == ApplicationStage.OFFER ? Interview.Status.COMPLETED : Interview.Status.SCHEDULED);
                iv.setCreatedBy(poster.getId());
                interviews.save(iv);
            }
            if (target != ApplicationStage.APPLIED && target != ApplicationStage.WITHDRAWN) {
                message(a.getId(), poster.getId(), "Hi " + cand.getFullName().split(" ")[0] + ", thanks for applying to " + job.getTitle() + "! We enjoyed reviewing your profile.", created.plus(20, ChronoUnit.HOURS), true);
                message(a.getId(), cand.getId(), "Thank you! I'm very interested and happy to share more details about my work.", created.plus(26, ChronoUnit.HOURS), true);
                if (target == ApplicationStage.INTERVIEW) {
                    message(a.getId(), poster.getId(), "I've sent a calendar invite for the technical interview. Let me know if the time works for you.", changed, false);
                }
            }
        }
    }

    private void message(Long applicationId, Long senderId, String body, Instant at, boolean read) {
        var m = new Message();
        m.setApplicationId(applicationId);
        m.setSenderId(senderId);
        m.setBody(body);
        m.setCreatedAt(at.isAfter(now) ? now : at);
        if (read) m.setReadAt(m.getCreatedAt().plus(1, ChronoUnit.HOURS));
        messages.save(m);
    }

    private void candidateExtras(User demo, List<Job> jobList) {
        for (int idx : new int[]{12, 27, 18, 2}) {
            var s = new SavedJob(demo.getId(), jobList.get(idx).getId());
            s.setCreatedAt(now.minus(idx % 5 + 1, ChronoUnit.DAYS));
            saved.save(s);
        }
        var a1 = new JobAlert();
        a1.setUserId(demo.getId());
        a1.setName("Remote Java roles");
        a1.setKeywords("java");
        a1.setWorkMode(REMOTE);
        a1.setCategory(ENGINEERING);
        a1.setMatchCount(2);
        a1.setLastMatchedAt(now.minus(2, ChronoUnit.DAYS));
        alerts.save(a1);
        var a2 = new JobAlert();
        a2.setUserId(demo.getId());
        a2.setName("Angular in Dhaka");
        a2.setKeywords("angular");
        a2.setLocation("Dhaka");
        a2.setMinSalary(2000);
        a2.setMatchCount(2);
        alerts.save(a2);
        notify(demo.getId(), "STAGE", "You're through to the interview stage", "Senior Backend Engineer (Java) at Nimbus Labs", "/me/applications");
        notify(demo.getId(), "INTERVIEW", "Interview scheduled", "Technical interview: Senior Backend Engineer (Java)", "/me/interviews");
        notify(demo.getId(), "ALERT", "2 new jobs match \"Remote Java roles\"", "Including Senior Backend Engineer (Java) at Nimbus Labs", "/jobs?q=java&workMode=REMOTE");
    }

    private void notify(Long userId, String type, String title, String body, String link) {
        var n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setLink(link);
        n.setCreatedAt(now.minus(random.nextInt(48), ChronoUnit.HOURS));
        notifications.save(n);
    }

    private static JobReport report(Job job, Long reporterId, String reason, String details) {
        var r = new JobReport();
        r.setJob(job);
        r.setReporterId(reporterId);
        r.setReason(reason);
        r.setDetails(details);
        return r;
    }
}
