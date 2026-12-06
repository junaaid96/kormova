-- Kormova job portal schema (PostgreSQL 18 + pgvector)
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE companies (
    id            BIGSERIAL PRIMARY KEY,
    slug          VARCHAR(120) NOT NULL UNIQUE,
    name          VARCHAR(160) NOT NULL,
    tagline       VARCHAR(240),
    description   TEXT,
    industry      VARCHAR(80)  NOT NULL,
    size_range    VARCHAR(40),
    website       VARCHAR(240),
    headquarters  VARCHAR(120),
    founded_year  INT,
    brand_color   VARCHAR(16)  NOT NULL DEFAULT '#4f46e5',
    perks         TEXT         NOT NULL DEFAULT '',
    verified      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id             BIGSERIAL PRIMARY KEY,
    email          VARCHAR(160) NOT NULL UNIQUE,
    password_hash  VARCHAR(200) NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('CANDIDATE', 'EMPLOYER', 'ADMIN')),
    company_id     BIGINT REFERENCES companies (id),
    headline       VARCHAR(160),
    location       VARCHAR(120),
    phone          VARCHAR(40),
    avatar_color   VARCHAR(16)  NOT NULL DEFAULT '#6366f1',
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_login_at  TIMESTAMPTZ
);
CREATE INDEX users_company_idx ON users (company_id);

CREATE TABLE candidate_profiles (
    user_id              BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    summary              TEXT,
    years_experience     INT          NOT NULL DEFAULT 0,
    experience_level     VARCHAR(20)  NOT NULL DEFAULT 'MID',
    skills               TEXT         NOT NULL DEFAULT '',
    desired_title        VARCHAR(120),
    desired_salary       INT,
    preferred_work_mode  VARCHAR(20),
    open_to_work         BOOLEAN      NOT NULL DEFAULT TRUE,
    linkedin_url         VARCHAR(240),
    github_url           VARCHAR(240),
    portfolio_url        VARCHAR(240),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE experiences (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title        VARCHAR(140) NOT NULL,
    company      VARCHAR(140) NOT NULL,
    start_date   DATE,
    end_date     DATE,
    is_current   BOOLEAN      NOT NULL DEFAULT FALSE,
    description  TEXT,
    sort_order   INT          NOT NULL DEFAULT 0
);
CREATE INDEX experiences_user_idx ON experiences (user_id);

CREATE TABLE educations (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    school      VARCHAR(160) NOT NULL,
    degree      VARCHAR(140),
    field       VARCHAR(140),
    start_year  INT,
    end_year    INT,
    sort_order  INT          NOT NULL DEFAULT 0
);
CREATE INDEX educations_user_idx ON educations (user_id);

CREATE TABLE resumes (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    file_name       VARCHAR(200) NOT NULL,
    content_type    VARCHAR(100) NOT NULL,
    size_bytes      BIGINT       NOT NULL,
    storage_key     VARCHAR(200) NOT NULL,
    extracted_text  TEXT,
    is_default      BOOLEAN      NOT NULL DEFAULT FALSE,
    uploaded_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX resumes_user_idx ON resumes (user_id);

CREATE TABLE jobs (
    id                BIGSERIAL PRIMARY KEY,
    slug              VARCHAR(180) NOT NULL UNIQUE,
    company_id        BIGINT       NOT NULL REFERENCES companies (id),
    posted_by         BIGINT       NOT NULL REFERENCES users (id),
    title             VARCHAR(160) NOT NULL,
    summary           VARCHAR(400),
    description       TEXT         NOT NULL,
    responsibilities  TEXT,
    requirements      TEXT,
    benefits          TEXT,
    skills            TEXT         NOT NULL DEFAULT '',
    category          VARCHAR(60)  NOT NULL,
    employment_type   VARCHAR(20)  NOT NULL,
    work_mode         VARCHAR(20)  NOT NULL,
    experience_level  VARCHAR(20)  NOT NULL,
    location          VARCHAR(120) NOT NULL,
    salary_min        INT,
    salary_max        INT,
    salary_currency   VARCHAR(3)   NOT NULL DEFAULT 'USD',
    openings          INT          NOT NULL DEFAULT 1,
    status            VARCHAR(20)  NOT NULL,
    featured          BOOLEAN      NOT NULL DEFAULT FALSE,
    view_count        INT          NOT NULL DEFAULT 0,
    moderation_note   VARCHAR(400),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at      TIMESTAMPTZ,
    expires_at        DATE,
    version           BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT jobs_salary_range CHECK (salary_min IS NULL OR salary_max IS NULL OR salary_min <= salary_max)
);
CREATE INDEX jobs_status_published_idx ON jobs (status, published_at DESC);
CREATE INDEX jobs_company_idx ON jobs (company_id);
CREATE INDEX jobs_category_idx ON jobs (category);

CREATE TABLE saved_jobs (
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    job_id      BIGINT      NOT NULL REFERENCES jobs (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, job_id)
);

CREATE TABLE job_alerts (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name              VARCHAR(120) NOT NULL,
    keywords          VARCHAR(200),
    category          VARCHAR(60),
    work_mode         VARCHAR(20),
    experience_level  VARCHAR(20),
    location          VARCHAR(120),
    min_salary        INT,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    match_count       INT          NOT NULL DEFAULT 0,
    last_matched_at   TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX job_alerts_user_idx ON job_alerts (user_id);

CREATE TABLE applications (
    id                BIGSERIAL PRIMARY KEY,
    job_id            BIGINT      NOT NULL REFERENCES jobs (id) ON DELETE CASCADE,
    candidate_id      BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    resume_id         BIGINT REFERENCES resumes (id) ON DELETE SET NULL,
    cover_letter      TEXT,
    stage             VARCHAR(20) NOT NULL,
    match_score       INT,
    rating            INT CHECK (rating IS NULL OR rating BETWEEN 1 AND 5),
    employer_notes    TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    stage_changed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT      NOT NULL DEFAULT 0,
    UNIQUE (job_id, candidate_id)
);
CREATE INDEX applications_candidate_idx ON applications (candidate_id);
CREATE INDEX applications_job_stage_idx ON applications (job_id, stage);

CREATE TABLE application_events (
    id              BIGSERIAL PRIMARY KEY,
    application_id  BIGINT      NOT NULL REFERENCES applications (id) ON DELETE CASCADE,
    from_stage      VARCHAR(20),
    to_stage        VARCHAR(20) NOT NULL,
    actor_id        BIGINT REFERENCES users (id) ON DELETE SET NULL,
    note            VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX application_events_app_idx ON application_events (application_id);

CREATE TABLE interviews (
    id                BIGSERIAL PRIMARY KEY,
    application_id    BIGINT       NOT NULL REFERENCES applications (id) ON DELETE CASCADE,
    title             VARCHAR(140) NOT NULL,
    scheduled_at      TIMESTAMPTZ  NOT NULL,
    duration_minutes  INT          NOT NULL DEFAULT 45,
    mode              VARCHAR(20)  NOT NULL,
    location          VARCHAR(240),
    notes             TEXT,
    status            VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED',
    created_by        BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX interviews_app_idx ON interviews (application_id);
CREATE INDEX interviews_time_idx ON interviews (scheduled_at);

CREATE TABLE messages (
    id              BIGSERIAL PRIMARY KEY,
    application_id  BIGINT      NOT NULL REFERENCES applications (id) ON DELETE CASCADE,
    sender_id       BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    body            TEXT        NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at         TIMESTAMPTZ
);
CREATE INDEX messages_app_idx ON messages (application_id, created_at);

CREATE TABLE notifications (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type        VARCHAR(40)  NOT NULL,
    title       VARCHAR(200) NOT NULL,
    body        VARCHAR(500),
    link        VARCHAR(240),
    read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX notifications_user_idx ON notifications (user_id, created_at DESC);

CREATE TABLE job_reports (
    id           BIGSERIAL PRIMARY KEY,
    job_id       BIGINT       NOT NULL REFERENCES jobs (id) ON DELETE CASCADE,
    reporter_id  BIGINT REFERENCES users (id) ON DELETE SET NULL,
    reason       VARCHAR(40)  NOT NULL,
    details      VARCHAR(500),
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at  TIMESTAMPTZ
);

-- Spring AI PgVectorStore (nomic-embed-text, 768 dims): job postings for semantic search and matching
CREATE TABLE vector_store (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content    TEXT,
    metadata   JSON,
    embedding  vector(768)
);
CREATE INDEX vector_store_embedding_idx ON vector_store USING hnsw (embedding vector_cosine_ops);
