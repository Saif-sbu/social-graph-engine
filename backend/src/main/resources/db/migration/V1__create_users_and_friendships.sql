-- Users -----------------------------------------------------------------------
-- "user" is a reserved word in PostgreSQL, so the table is "users".
CREATE TABLE users (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Case-insensitive uniqueness: "Ann@x.com" and "ann@x.com" collide.
-- Lookups must use lower(email) = lower(?) to hit this index.
CREATE UNIQUE INDEX users_email_lower_key ON users (lower(email));

-- Friendships -----------------------------------------------------------------
-- Each friendship is stored as two directed rows (A->B and B->A), so
-- "friends of X" is simply: SELECT friend_id FROM friendships WHERE user_id = X.
-- The application must always insert/delete both rows in one transaction.
CREATE TABLE friendships (
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    friend_id  BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT friendships_pkey PRIMARY KEY (user_id, friend_id),
    CONSTRAINT friendships_no_self CHECK (user_id <> friend_id)
);

-- The PK index (user_id, friend_id) already serves lookups by user_id.
-- This one serves lookups by friend_id, and makes ON DELETE CASCADE from
-- users fast (Postgres does not index foreign-key columns automatically).
CREATE INDEX friendships_friend_id_idx ON friendships (friend_id);
