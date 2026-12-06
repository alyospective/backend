CREATE SCHEMA IF NOT EXISTS users;

CREATE TABLE users.users (
    id                  uuid          PRIMARY KEY,
    email               varchar(254)  NOT NULL,
    password_hash       varchar(255)  NOT NULL,
    full_name           varchar(200)  NOT NULL,
    role                text          NOT NULL,
    status              text          NOT NULL DEFAULT 'ACTIVE',
    consent_accepted_at timestamptz,
    consent_version     varchar(20),
    version             bigint        NOT NULL DEFAULT 0,
    created_at          timestamptz   NOT NULL DEFAULT now(),

    CONSTRAINT uq_users_email UNIQUE (email),
    -- target of the composite FK (user_id, role) from the profile tables
    CONSTRAINT uq_users_id_role UNIQUE (id, role),
    CONSTRAINT ck_users_email_normalized CHECK (email = lower(btrim(email))),
    CONSTRAINT ck_users_role CHECK (role IN ('STUDENT', 'ADVISOR', 'ADMIN')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'BLOCKED')),
    CONSTRAINT ck_users_consent_pair
        CHECK ((consent_accepted_at IS NULL) = (consent_version IS NULL))
);

CREATE INDEX idx_users_role   ON users.users (role);
CREATE INDEX idx_users_status ON users.users (status);

CREATE TABLE users.supervisor_profiles (
    user_id uuid PRIMARY KEY,
    role text NOT NULL DEFAULT 'ADVISOR',
    about text,
    github_url varchar(300),
    contact varchar(200),

    CONSTRAINT ck_supervisor_profiles_role 
        CHECK (role = 'ADVISOR'),
    CONSTRAINT fk_supervisor_profiles_user
        FOREIGN KEY (user_id, role) 
        REFERENCES users.users (id, role)
        ON DELETE CASCADE,
    CONSTRAINT ck_supervisor_profiles_about_len 
        CHECK (char_length(about) <= 2000)
);

CREATE TABLE users.student_profiles (
    user_id uuid PRIMARY KEY,
    role text NOT NULL DEFAULT 'STUDENT',
    course smallint NOT NULL,
    direction varchar(200) NOT NULL,
    about text,
    github_url varchar(300),
    portfolio_url varchar(300),
    contact varchar(200),

    CONSTRAINT ck_student_profiles_role 
        CHECK (role = 'STUDENT'),
    CONSTRAINT ck_student_profiles_course CHECK (course BETWEEN 1 AND 6),
    CONSTRAINT fk_student_profiles_user 
        FOREIGN KEY (user_id, role) 
        REFERENCES users.users (id, role)
        ON DELETE CASCADE,
    CONSTRAINT ck_student_profiles_about_len CHECK (char_length(about) <= 2000)
);

CREATE TABLE users.auth_tokens (
    id         uuid          PRIMARY KEY,
    user_id    uuid          NOT NULL
               REFERENCES users.users (id) ON DELETE CASCADE,
    type       text          NOT NULL,
    token_hash varchar(128)  NOT NULL,
    expires_at timestamptz   NOT NULL,
    used_at    timestamptz,
    created_at timestamptz   NOT NULL DEFAULT now(),

    CONSTRAINT uq_auth_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_auth_tokens_type CHECK (type IN ('PASSWORD_RESET')),
    CONSTRAINT ck_auth_tokens_expiry CHECK (expires_at > created_at)
);

CREATE INDEX idx_auth_tokens_user_id    ON users.auth_tokens (user_id);
CREATE INDEX idx_auth_tokens_expires_at ON users.auth_tokens (expires_at);

