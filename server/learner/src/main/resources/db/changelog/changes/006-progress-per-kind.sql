--liquibase formatted sql

--  Per-(word, kind) progress. This is the grain both the new mastery test and
--  failure-aware scheduling need, and the grain list_progress does not have:
--  it is keyed (user, list, lexeme) with aggregate correct/wrong counters, so
--  it cannot answer "has this word passed produce_form?".
--
--  A CHILD TABLE, not a widened list_progress key, on purpose: wordsMastered
--  counts rows in list_progress, and adding kind_code to that primary key would
--  silently multiply the count by the number of kinds per word.
--
--  attempt already records this grain (exercise_type, is_correct, session_id)
--  and could answer the questions by aggregation. This table is the same
--  append-log-plus-rollup pattern the schema already uses - one INSERT into
--  attempt plus one UPSERT here per answered exercise - so reads stay cheap as
--  attempt grows.
--
--  sessions_seen is stored rather than derived because mastery requires
--  attempts across >= 3 DISTINCT sessions; counting distinct session_id from
--  attempt on every progress read is the query this table exists to avoid.
--  last_session_id is what makes the increment idempotent within one session.

--changeset artgr:006-progress-per-kind
CREATE TABLE list_progress_kind (
    user_id         bigint  NOT NULL,
    list_id         bigint  NOT NULL,
    lexeme_id       bigint  NOT NULL REFERENCES lexeme (id) ON DELETE CASCADE,
    kind_code       text    NOT NULL REFERENCES exercise_kind (code),
    correct_count   integer NOT NULL DEFAULT 0,
    wrong_count     integer NOT NULL DEFAULT 0,
    -- Outcome of the most recent attempt of this kind. Supports a future
    -- "currently knows" mastery rule; the current rule reads correct_count > 0,
    -- which makes mastery monotonic and keeps lists reliably completable.
    last_is_correct boolean,
    -- Distinct sessions this (word, kind) has appeared in - the >= 3 spaced
    -- gate reads this.
    sessions_seen   integer NOT NULL DEFAULT 0,
    last_session_id bigint,
    PRIMARY KEY (user_id, list_id, lexeme_id, kind_code),
    FOREIGN KEY (user_id, list_id) REFERENCES user_list (user_id, list_id) ON DELETE CASCADE
);

COMMENT ON TABLE list_progress_kind IS
    'Rollup of attempt at (user, list, word, kind) grain. list_progress stays the word-level rollup; this adds the kind dimension that mastery and failure-aware scheduling read.';

CREATE INDEX list_progress_kind_word_idx
    ON list_progress_kind (user_id, list_id, lexeme_id);

--rollback DROP TABLE IF EXISTS list_progress_kind;
