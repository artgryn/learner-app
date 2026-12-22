--liquibase formatted sql

--  Two unrelated-looking fixes that both concern how a row is read.
--
--  1. assemble stops applying to words of fewer than 4 letters. Building "och"
--     from o-c-h plus two decoys, or "i" from one letter plus one decoy, is not
--     an exercise - the answer is the prompt. The floor targets the citation
--     form, which is what AssembleBuilder actually asks for. 313 Swedish words
--     fall below it (4 of 1 letter, 58 of 2, 251 of 3); 90 of those are left
--     with `translate` as their only applicable kind, which is correct for a
--     function word whose entire content IS its translation.
--
--     THE SAME FLOOR LIVES IN AssembleBuilder.supports(). These two must agree:
--     the builder decides what a session serves, this view decides what progress
--     counts, and a divergence makes the denominator describe exercises that are
--     never asked. Change one, change the other.
--
--  2. A comment on base_lang, which reads as "the word's language" and is not.

--changeset artgr:008-assemble-minimum-length splitStatements:false
CREATE OR REPLACE VIEW lexeme_eligibility_v AS
WITH word AS (
    SELECT l.id,
           l.lang,
           l.pos,
           l.gender,
           l.lemma,
           cf.form_type                                         AS citation_type,
           -- The citation form itself, for the length floor below. Falls back
           -- to the lemma exactly as CitationFormResolver.citationFormString
           -- does, so uninflected words (no citation_form row) still measure
           -- the string a learner would be asked to build.
           max(wf.form) FILTER (WHERE cf.form_type IS NOT NULL
                                  AND wf.form_type = cf.form_type) AS citation_string,
           count(DISTINCT wf.form)                              AS distinct_forms,
           count(*) FILTER (WHERE cf.form_type IS NOT NULL
                              AND wf.form_type <> cf.form_type) AS non_citation_forms
      FROM lexeme l
      LEFT JOIN citation_form cf ON cf.lang = l.lang AND cf.pos = l.pos
      LEFT JOIN word_form wf     ON wf.lexeme_id = l.id
     GROUP BY l.id, l.lang, l.pos, l.gender, l.lemma, cf.form_type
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
           -- Mirrors each ExerciseBuilder.supports() exactly. Keep in step:
           -- the builder is the authority for what a session serves, this view
           -- for what progress counts against.
           CASE WHEN pos = 'noun' AND gender IS NOT NULL
                THEN 'en_ett' END,
           CASE WHEN has_partner
                THEN 'translate' END,
           CASE WHEN has_partner AND distinct_forms >= 1
                     AND length(coalesce(citation_string, lemma)) >= 4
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

COMMENT ON COLUMN lexeme_exercise_eligibility.base_lang IS
    'The LEARNER''S known language, not the word''s. The word''s own language is lexeme.lang (always sv today) and is already implied by lexeme_id. Keyed this way because translate and assemble need a translation partner in the learner''s base language, so one Swedish word yields a different kind set for an English learner than for a German one - storing the target language here instead would collapse those into one row and carry no information.';

--rollback SELECT 1;
