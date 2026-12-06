# Kormova

[![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)](https://openjdk.org/projects/jdk/25/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-2.1-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![Angular](https://img.shields.io/badge/Angular-22.3-DD0031?logo=angular&logoColor=white)](https://angular.dev)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind-4-06B6D4?logo=tailwindcss&logoColor=white)](https://tailwindcss.com)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18%20%2B%20pgvector-4169E1?logo=postgresql&logoColor=white)](https://github.com/pgvector/pgvector)
[![Tests](https://img.shields.io/badge/tests-38%20backend%20%C2%B7%2012%20unit%20%C2%B7%2013%20e2e-brightgreen)](#testing)
[![Playwright](https://img.shields.io/badge/E2E-Playwright-2EAD33?logo=playwright&logoColor=white)](https://playwright.dev)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](docker-compose.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**Kormova** (from *kormo*, কর্ম — "work") is an AI-native job portal for candidates, employers and admins: rich job
search with facets, company pages, saved jobs and alerts, a kanban applicant-tracking system, interviews, real-time
messaging and notifications, moderation and analytics — in one monorepo with a **Spring Boot 4.2 / Java 25** API and
an **Angular 22** (zoneless, signals) SPA.

Its AI features are built with **Spring AI** and run on a local **Ollama** model by default — no API key, no cost.
A free Groq or Gemini key works too, and **every AI feature has a deterministic fallback**, so the app is fully usable
with no model at all.

> Kormova merges and replaces the earlier `job_portal_app_frontend` + `job_portal_app_backend` repositories.

---

## Contents
- [Features](#features)
- [Unique AI features](#unique-ai-features)
- [Screenshots](#screenshots)
- [Architecture](#architecture)
- [Run locally](#run-locally)
- [Demo logins](#demo-logins)
- [AI setup](#ai-setup)
- [Testing](#testing)
- [Project layout](#project-layout)
- [License](#license)

## Features

**Candidates**
- Search with full-text queries, filters (category, type, work mode, level, location, monthly salary, posted within), live facet counts and sorting, plus your match score on every card
- Profile with experience, education, skills and multiple resumes (PDF / DOCX / TXT, up to 5 MB). A completeness meter tells you what to add next
- Saved jobs and job alerts that report how many jobs currently match
- Application tracker with a stage timeline, withdrawal, upcoming interviews (with an `.ics` calendar download) and unread messages

**Employers**
- Company profile with brand colour, perks, a verified badge and a public page showing open jobs and how quickly the company responds
- Rich job posts: summary, responsibilities, requirements, benefits, skills, salary range, openings and closing date. Posts can be saved as drafts, duplicated, closed or reopened
- **Kanban ATS**: drag-and-drop or keyboard "Move to…" through *Applied → Screening → Interview → Offer → Hired / Not selected*, enforced by a state machine
- Applicant drawer with the match breakdown, resume download, star rating and private notes, stage history, interview booking and messaging
- Hiring analytics: funnel, applications per day, job performance, top applicant skills, average match score, days to hire and responsiveness

**Admins**
- Moderation queue: jobs from unverified companies wait for review, with an automatic inclusivity score and flags
- Job reports from visitors, user activation, company verification, platform analytics, and a button to rebuild the AI index

**Everywhere**
- Live notifications, messages and pipeline updates over **Server-Sent Events** (with automatic reconnect)
- SEO: server-rendered sitemap, per-job titles and meta tags, and **JobPosting JSON-LD** for Google for Jobs
- Accessibility (skip link, labelled controls, keyboard-operable kanban, `aria-live` toasts), **dark mode** and a responsive layout from 360 px up
- One-click **demo login** for each role, backed by realistic seed data: 8 companies, 44 jobs, 12 candidates and 31 applications

## Unique AI features

Each feature tries the configured LLM first and falls back to a deterministic engine. The UI labels every result
**AI** or **Smart fallback**.

| Feature | With a model (Spring AI) | Without a model |
|---|---|---|
| **Resume parsing** | Structured extraction (`ChatClient` → typed record) of name, contact details, skills, roles and education; you review it before it's applied to your profile | Heuristic parser: sections, regexes and the skill catalogue |
| **Semantic job matching** | Explainable 0–100 score that combines skills, experience, work mode and salary with **pgvector cosine similarity** (`nomic-embed-text`, HNSW index), plus a short "why this fits" summary | The same weighted factors without the semantic term, and a rule-based summary |
| **AI talent picks** | Employers see the candidates who best fit a job, ranked by the same engine, with reasons | ✓ |
| **Job-description writer** | A complete, inclusive draft from the title, skills and notes | Role-library templates |
| **Bias & inclusivity checker** | Live as you type: gender-coded words, age bias, jargon such as "rockstar", gendered pronouns and a missing salary, with one-click alternatives and a 0–100 score | Always rule-based, so it's instant and explainable |
| **Cover-letter helper** | Tailored to the job and your profile, in a professional, enthusiastic or concise tone | Structured template using your matching skills |
| **Mock interview** | Role-specific technical and behavioural questions, plus **STAR feedback** on your answers | Curated question bank and STAR scoring |
| **Skill-gap analysis** | Readiness score, what the market asks for, your strengths, and a week-by-week learning plan with free resources | Market demand computed from live postings |
| **Salary insights** | — (data-driven) | Percentiles by level, work mode and category, pay by skill, remote premium, and highlights |

## Screenshots

| | |
|---|---|
| ![Home](docs/screenshots/01-home.png) **Home** | ![Demo login](docs/screenshots/02-login-demo-accounts.png) **One-click demo logins** |
| ![Candidate dashboard](docs/screenshots/03-candidate-dashboard.png) **Candidate dashboard** | ![Search](docs/screenshots/04-search-facets-match-scores.png) **Search, facets and match scores** |
| ![Semantic match](docs/screenshots/05-job-semantic-match-explained.png) **Explainable pgvector match** | ![Cover letter](docs/screenshots/06-ai-cover-letter.png) **AI cover letter** |
| ![Resume parsing](docs/screenshots/07-ai-resume-parsing.png) **AI resume parsing** | ![Skill gap](docs/screenshots/08-ai-skill-gap-plan.png) **Skill-gap learning plan** |
| ![Mock interview](docs/screenshots/09-ai-mock-interview.png) **Mock interview** | ![Applications](docs/screenshots/10-candidate-applications.png) **Application tracker** |
| ![Employer analytics](docs/screenshots/11-employer-analytics.png) **Hiring analytics** | ![Kanban](docs/screenshots/12-kanban-ats.png) **Kanban ATS** |
| ![Talent](docs/screenshots/13-ai-talent-matching.png) **AI talent picks** | ![Writer + bias](docs/screenshots/14-ai-job-writer-bias-check.png) **AI writer and live bias check** |
| ![Salaries](docs/screenshots/15-salary-insights.png) **Salary insights** | ![Messages](docs/screenshots/16-messaging.png) **Real-time messaging** |
| ![Admin](docs/screenshots/17-admin-analytics.png) **Platform analytics** | ![Moderation](docs/screenshots/19-admin-moderation.png) **Moderation queue** |
| ![Dark mode](docs/screenshots/20-dark-mode.png) **Dark mode** | ![Mobile](docs/screenshots/18-mobile-search.png) **Responsive** |

The screenshots are generated by Playwright (`e2e/tests/screenshots.spec.ts`) against freshly seeded data with Ollama running.

## Architecture

```mermaid
flowchart LR
  subgraph Browser
    SPA["Angular 22 SPA<br/>zoneless · signals · Tailwind 4"]
  end
  subgraph API["Spring Boot 4.2 · Java 25 (virtual threads)"]
    direction TB
    SEC["Security filter chain<br/>JWT resource server · rate limiter"]
    CTRL["REST controllers<br/>Bean Validation · Problem Details · OpenAPI"]
    SVC["Domain services<br/>jobs · applications (state machine) · profiles<br/>companies · interviews · messaging · alerts · admin"]
    EVT["Spring events<br/>notifications · re-indexing"]
    SSE["SSE hub<br/>notifications · messages · pipeline"]
    AI["AI gateway (Spring AI)<br/>ChatClient · EmbeddingModel"]
    FB["Deterministic fallbacks<br/>heuristic parser · bias rules · templates · question bank"]
    SEC --> CTRL --> SVC
    SVC --> EVT --> SSE
    SVC --> AI
    AI -. no model / error .-> FB
  end
  DB[("PostgreSQL 18<br/>+ pgvector (HNSW)<br/>Flyway")]
  LLM["Ollama (default)<br/>qwen2.5 · nomic-embed-text<br/>or Groq / Gemini"]
  FS[("Resume storage")]
  SPA -- "REST /api (JWT)" --> SEC
  SSE -- "text/event-stream" --> SPA
  SVC --> DB
  AI --> DB
  AI --> LLM
  SVC --> FS
```

**Design principles**
- **Layered, feature-packaged code**: `job`, `application`, `ai`, and so on, each with controller → service → repository and DTO records. JPA entities never leave the service layer
- **SOLID and patterns**:
  - *Strategy*: `MatchFactor` implementations and `ResumeParser` (AI or heuristic)
  - *Chain with fallback*: the AI gateway
  - *State machine*: `ApplicationStage.next()`
  - *Observer*: domain events → notifications, SSE and re-indexing
  - *Template* fallbacks
  - The match engine is pure and deterministic, so it's unit-tested without Spring
- **KISS and DRY**: one AI gateway decides "model or fallback" for every feature, and one `ProblemDetail` error format is used everywhere
- **Security**:
  - Stateless JWT (HS256) with role-based method security
  - BCrypt passwords
  - Ownership checks on every resource
  - Upload type and size validation
  - Per-IP rate limits on sign-in and AI endpoints (429 with `Retry-After`)
  - Strict CORS
- **Performance**:
  - Entity graphs and batch fetching (no N+1)
  - No database connection is held while an LLM call runs
  - HNSW vector index, virtual threads, and gzip
- **API**: OpenAPI 3 / Swagger UI at `http://localhost:8082/swagger-ui.html`

## Run locally

Ports are chosen so Kormova never clashes with a native PostgreSQL (5432) or sibling projects: **Postgres 5435 · API 8082 · web 4202**.

### Option A: Docker (everything)

```bash
cp .env.example .env                      # safe defaults
docker compose up -d --build              # pgvector Postgres + API + web  →  http://localhost:4202
TZ=Asia/Dhaka docker compose up -d        # optional: show times in your zone

# AI in containers (optional), using either a bundled Ollama…
docker compose --profile ai up -d
docker compose exec ollama ollama pull qwen2.5:3b
docker compose exec ollama ollama pull nomic-embed-text
# …or an Ollama already running on your machine (start it with OLLAMA_HOST=0.0.0.0)
DOCKER_OLLAMA_URL=http://host.docker.internal:11434 docker compose up -d

docker compose down                       # stop (add -v to wipe data)
```

On macOS with colima: `colima start --cpu 4 --memory 4` first, and `colima stop` afterwards.

### Option B: native

Requirements: JDK 25, Node 24+, PostgreSQL 18 with pgvector (or `docker compose up -d postgres`), and optionally Ollama.

```bash
cp .env.example .env
# Database (if not using the compose service):
#   createuser kormova -P   (password: kormova);  createdb -O kormova -p 5435 kormova
#   psql -p 5435 -d kormova -c 'create extension vector'

cd backend && ./mvnw spring-boot:run      # API on :8082. Flyway migrates and the demo data is seeded on first start
cd frontend && npm ci && npm start        # http://localhost:4202 (proxies /api to :8082)
```

## Demo logins

On the login page, click **Continue as Candidate / Employer / Admin**, or sign in with:

| Role | Email | Password | Who |
|---|---|---|---|
| Candidate | `candidate@kormova.dev` | `Candidate@123` | Ayesha Rahman, full-stack developer |
| Employer | `employer@kormova.dev` | `Employer@123` | Junaid Islam, Head of Talent at Nimbus Labs (verified) |
| Admin | `admin@kormova.dev` | `Admin@123` | Platform moderator |

Set `SEED_DEMO_DATA=false` to start with an empty platform.

## AI setup

| Provider | `.env` |
|---|---|
| **Ollama** (default, local, free) | `AI_CHAT_PROVIDER=ollama`, `AI_EMBEDDING_PROVIDER=ollama`, `OLLAMA_CHAT_MODEL=qwen2.5:3b`, `OLLAMA_EMBEDDING_MODEL=nomic-embed-text`. Run `ollama pull qwen2.5:3b && ollama pull nomic-embed-text` first |
| **Groq** (free tier) | `AI_CHAT_PROVIDER=openai`, `OPENAI_API_KEY=gsk_…`, `OPENAI_BASE_URL=https://api.groq.com/openai/v1`, `OPENAI_CHAT_MODEL=llama-3.3-70b-versatile` |
| **Gemini** (free tier) | `AI_CHAT_PROVIDER=openai`, `AI_EMBEDDING_PROVIDER=openai`, `OPENAI_API_KEY=…`, `OPENAI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai`, `OPENAI_CHAT_MODEL=gemini-2.5-flash`, `OPENAI_EMBEDDING_MODEL=gemini-embedding-001` |
| **None** | `AI_CHAT_PROVIDER=none`, `AI_EMBEDDING_PROVIDER=none`. Every feature uses its fallback |

`GET /api/ai/status` shows what's active. Embeddings are 768-dimensional; jobs are indexed on startup and whenever they
change. Admins can rebuild the index from the dashboard.

## Testing

| Suite | Command | Count |
|---|---|---|
| Backend unit (JUnit 6 + AssertJ): match engine, bias checker, resume parser, skill catalogue, workflow, rate limiter… | `cd backend && ./mvnw test` | 21 |
| Backend integration (Testcontainers `pgvector/pgvector:pg18`, real Flyway schema and seed, MockMvc + Spring Security): auth, roles, validation Problem Details, search and facets, the full hiring flow, moderation, AI fallbacks, OpenAPI | `cd backend && ./mvnw verify` (needs Docker) | 17 |
| Frontend unit (Vitest): formatting, query params, resume dates, auth session and guards | `cd frontend && npm test` | 12 |
| End-to-end (Playwright, fails on any console error or unexpected API error): every page for every role, plus the whole hiring story with fresh accounts | `cd e2e && npm ci && npx playwright install chromium && npm test` | 13 |
| README screenshots | `cd e2e && SCREENSHOTS=1 npx playwright test screenshots` | 20 images |

With colima, run integration tests with
`DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock ./mvnw verify`.
The e2e suite runs against `ng serve` + a native API, or against `docker compose up`; both default to `http://localhost:4202`.

## Project layout

```
kormova/
├── backend/            Spring Boot 4.2 API (dev.kormova.*), Flyway migrations, Dockerfile
│   └── src/main/java/dev/kormova/
│       ├── ai/         gateway, match engine + factors, resume parsers, writer, bias checker, coach services
│       ├── application/ interview/ messaging/ notification/   hiring workflow + real-time
│       ├── job/ company/ profile/ alert/ insights/ seo/       marketplace
│       ├── admin/ analytics/ user/ security/ common/ config/ seed/ storage/
├── frontend/           Angular 22 SPA (core/ shared/ features/{public,auth,candidate,employer,admin,messages}), nginx Dockerfile
├── e2e/                Playwright suites + screenshot generator
├── docs/screenshots/   README images
├── docker-compose.yml  pgvector Postgres · API · web · optional Ollama
└── .env.example        all settings with safe defaults
```

## License

[MIT](LICENSE) © 2026 Md. Junaidul Islam
