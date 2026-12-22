--liquibase formatted sql

--  The exercise-kind registry: what kinds exist, how a client draws each one,
--  and which target languages offer them.
--
--  WHY A TABLE AND NOT THE exercise_type ENUM: a native enum needs ALTER TYPE
--  plus a lockstep redeploy of the Java enum for every new kind, which makes
--  adding a language a schema migration. Rows make it an INSERT.
--
--  render_shape is the load-bearing column. It is what lets a client built
--  today draw a kind invented later: the six current kinds collapse onto three
--  shapes, and OptionsPayload / EnEttPayload / TranslatePayload are already the
--  same wire shape. Without it, an open vocabulary is useless to clients.
--
--  SCOPING: a kind reaches a language two ways. `requires_feature` gates on a
--  grammatical property (gender choice belongs to every language WITH gender,
--  not re-registered per language); language_exercise_kind is the explicit
--  enumeration. needs_partner marks kinds that depend on the language PAIR
--  rather than the target alone - `translate` needs a translation partner in
--  the learner's base language, which no per-target row can express.

--changeset artgr:002-exercise-kind-registry
CREATE TABLE exercise_kind (
    code             text PRIMARY KEY,
    render_shape     text    NOT NULL
        CHECK (render_shape IN ('single_choice', 'multi_choice', 'assemble')),
    -- Grammatical property the target language must have, e.g. 'gender'.
    -- NULL = no feature gate.
    requires_feature  text,
    -- TRUE = also needs a translation partner in the learner's base language,
    -- so applicability depends on the pair and is resolved at runtime.
    needs_partner     boolean NOT NULL DEFAULT false,
    sort_order        integer NOT NULL DEFAULT 100
);

COMMENT ON TABLE exercise_kind IS
    'Catalog of exercise kinds. Adding a kind is an INSERT plus one ExerciseBuilder bean - never a schema change.';

-- Which target languages offer which kinds. A junction rather than a column on
-- exercise_kind because one kind (gender choice) legitimately serves several
-- languages and not others.
CREATE TABLE language_exercise_kind (
    target_lang char(2) NOT NULL REFERENCES language (code),
    kind_code   text    NOT NULL REFERENCES exercise_kind (code) ON DELETE CASCADE,
    PRIMARY KEY (target_lang, kind_code)
);

-- The six kinds that exist today, unchanged in meaning. en_ett keeps its
-- Swedish-specific code deliberately: renaming it to a generic gender_choice
-- is a separate, breaking decision (it appears in swagger and the client), and
-- requires_feature='gender' already carries the generalization.
INSERT INTO exercise_kind (code, render_shape, requires_feature, needs_partner, sort_order) VALUES
    ('translate',    'single_choice', NULL,     true,  10),
    ('assemble',     'assemble',      NULL,     true,  20),
    ('en_ett',       'single_choice', 'gender', false, 30),
    ('base_form',    'single_choice', NULL,     false, 40),
    ('produce_form', 'single_choice', NULL,     false, 50),
    ('multi_select', 'multi_choice',  NULL,     false, 60);

-- Swedish offers all six. English is a base language today, never a target, so
-- it gets no registrations - and en_ett could not apply to it anyway: no
-- English lexeme carries a gender (verified: 0 of 2,791).
INSERT INTO language_exercise_kind (target_lang, kind_code)
SELECT 'sv', code FROM exercise_kind;

--rollback DROP TABLE IF EXISTS language_exercise_kind;
--rollback DROP TABLE IF EXISTS exercise_kind;
