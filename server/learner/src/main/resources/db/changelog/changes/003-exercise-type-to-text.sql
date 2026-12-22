--liquibase formatted sql

--  Retire the native exercise_type enum in favour of text keyed to
--  exercise_kind, so the vocabulary opens without a schema migration.
--
--  TIMING: this runs while `attempt` holds 0 rows, which makes it a pure type
--  change with no data conversion. It gets strictly more expensive every day
--  real answers accumulate - the USING clauses handle existing rows correctly,
--  but on a large attempt table this becomes a long table rewrite under lock
--  rather than a near-metadata change.
--
--  The FK on attempt.exercise_type is what keeps the open vocabulary honest: a
--  kind code can only be written if it is registered. list.allowed_exercises
--  gets no FK (Postgres cannot reference from an array element); it is
--  validated in the service layer instead.

--changeset artgr:003-exercise-type-to-text
ALTER TABLE attempt
    ALTER COLUMN exercise_type TYPE text USING exercise_type::text;

ALTER TABLE attempt
    ADD CONSTRAINT attempt_exercise_type_fkey
        FOREIGN KEY (exercise_type) REFERENCES exercise_kind (code);

ALTER TABLE list
    ALTER COLUMN allowed_exercises TYPE text[] USING allowed_exercises::text[];

COMMENT ON COLUMN list.allowed_exercises IS
    'Editorial restriction, NOT capability: what a curator permits for this list. NULL = all registered kinds. The effective set per word is this intersected with the word''s applicable kinds, so a value naming kinds no word supports yields an unteachable list - validate on write.';

DROP TYPE exercise_type;

--rollback CREATE TYPE exercise_type AS ENUM ('en_ett','assemble','translate','base_form','produce_form','multi_select');
--rollback ALTER TABLE list ALTER COLUMN allowed_exercises TYPE exercise_type[] USING allowed_exercises::exercise_type[];
--rollback ALTER TABLE attempt DROP CONSTRAINT attempt_exercise_type_fkey;
--rollback ALTER TABLE attempt ALTER COLUMN exercise_type TYPE exercise_type USING exercise_type::exercise_type;
