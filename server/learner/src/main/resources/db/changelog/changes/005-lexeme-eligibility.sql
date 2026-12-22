--liquibase formatted sql

--  Which exercise kinds each word can support. The VIEW is the definition; the
--  TABLE is a snapshot of it, and is DELIBERATELY LEFT EMPTY by this changeset.
--
--  !! HARD RULE WHILE THE TABLE IS EMPTY !!
--  No code path may read the table as authoritative. An empty `eligible` array
--  is indistinguishable from "this word supports nothing", which would make
--  every word unteachable and every progress denominator zero. Readers go
--  through the view (measured 1.2 ms for a 16-word list) until the populating
--  migration lands. That is 008, and it is not scheduled here.
--
--  WHY (lexeme_id, base_lang) AND NOT A COLUMN ON lexeme: four of the six kinds
--  depend only on the target word, but translate and assemble need a
--  translation partner in the LEARNER'S base language. A single column cannot
--  express that and would be quietly wrong the day a second base language is
--  added. It does not belong on word_form either: that table is one row per
--  (lexeme, form_type), so the value would be duplicated once per form.
--
--  WHEN POPULATING (008): recompute the WHOLE table at the END of an ingestion
--  run, never per row. Full rebuild measured 49 ms for 3,001 lexemes, so no
--  incremental invalidation is warranted. Per-row computation would be WRONG:
--  distractor availability depends on same-pos siblings existing, so a language
--  ingested from zero would record early words as ineligible for translate,
--  base_form and multi_select and never revisit them.

--changeset artgr:005-lexeme-eligibility splitStatements:false
CREATE VIEW lexeme_eligibility_v AS
WITH word AS (
    SELECT l.id,
           l.lang,
           l.pos,
           l.gender,
           cf.form_type                                         AS citation_type,
           count(DISTINCT wf.form)                              AS distinct_forms,
           count(*) FILTER (WHERE cf.form_type IS NOT NULL
                              AND wf.form_type <> cf.form_type) AS non_citation_forms
      FROM lexeme l
      LEFT JOIN citation_form cf ON cf.lang = l.lang AND cf.pos = l.pos
      LEFT JOIN word_form wf     ON wf.lexeme_id = l.id
     GROUP BY l.id, l.lang, l.pos, l.gender, cf.form_type
),
pair AS (
    SELECT w.*,
           p.code AS base_lang,
           EXISTS (
               SELECT 1
                 FROM translation t
                 JOIN lexeme e ON e.id = CASE WHEN t.lexeme_a = w.id
                                              THEN t.lexeme_b ELSE t.lexeme_a END
                WHERE (t.lexeme_a = w.id OR t.lexeme_b = w.id)
                  AND e.lang = p.code
           ) AS has_partner
      FROM word w
      CROSS JOIN language p
     WHERE p.code <> w.lang
)
SELECT id AS lexeme_id,
       base_lang,
       array_remove(ARRAY[
           -- Mirrors ExerciseGenerator.eligibleTypes exactly. Keep the two in
           -- step: each ExerciseBuilder.supports() is the authority for its own
           -- kind, and this view must agree or progress totals drift from what
           -- sessions actually serve.
           CASE WHEN pos = 'noun' AND gender IS NOT NULL
                THEN 'en_ett' END,
           CASE WHEN has_partner
                THEN 'translate' END,
           CASE WHEN has_partner AND distinct_forms >= 1
                THEN 'assemble' END,
           CASE WHEN citation_type IS NOT NULL AND non_citation_forms > 0
                THEN 'base_form' END,
           CASE WHEN citation_type IS NOT NULL AND non_citation_forms > 0
                     AND distinct_forms >= 2
                THEN 'produce_form' END,
           CASE WHEN distinct_forms >= 2
                THEN 'multi_select' END
       ], NULL) AS eligible
  FROM pair;

COMMENT ON VIEW lexeme_eligibility_v IS
    'Authoritative definition of per-word exercise applicability. Does NOT apply language_exercise_kind scoping or list.allowed_exercises - callers intersect.';

CREATE TABLE lexeme_exercise_eligibility (
    lexeme_id   bigint      NOT NULL REFERENCES lexeme (id) ON DELETE CASCADE,
    base_lang   char(2)     NOT NULL REFERENCES language (code),
    eligible    text[]      NOT NULL,
    computed_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (lexeme_id, base_lang)
);

COMMENT ON TABLE lexeme_exercise_eligibility IS
    'Snapshot of lexeme_eligibility_v. INTENTIONALLY EMPTY until changeset 008 - an empty row set means "not computed", never "supports nothing". Read through the view, not this table, while it is empty.';

--rollback DROP TABLE IF EXISTS lexeme_exercise_eligibility;
--rollback DROP VIEW IF EXISTS lexeme_eligibility_v;
