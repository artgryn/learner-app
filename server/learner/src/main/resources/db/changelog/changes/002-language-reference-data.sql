--liquibase formatted sql

--  The language table as reference data, owned by the changelog.
--
--  WHY THIS EXISTS: 01_schema.sql creates `language` but seeds nothing, so the
--  rows arrived from seed scripts (dev) or the test fixture (tests). Every
--  table added below keys to language(code) - language_exercise_kind,
--  citation_form, lexeme_exercise_eligibility - so their seed rows cannot be
--  inserted while the table is empty. Reference data that later migrations
--  depend on has to live in the changelog, not in a fixture that runs after it.
--
--  Idempotent on purpose: learner_db already holds both rows, and the test
--  fixture inserts them too.

--changeset artgr:002-language-reference-data
INSERT INTO language (code, name) VALUES
    ('sv', 'Swedish'),
    ('en', 'English')
ON CONFLICT (code) DO NOTHING;

--rollback SELECT 1;
