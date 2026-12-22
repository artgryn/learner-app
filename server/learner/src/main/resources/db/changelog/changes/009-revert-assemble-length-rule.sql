--liquibase formatted sql

--  Reverts the length floor 008 put into lexeme_eligibility_v.
--
--  WHY IT WAS WRONG: length is not what makes assembling a word pointless.
--  It excluded two-letter CONTENT nouns - by (village), ed (oath), ek (oak),
--  fe (fairy), hy (complexion), is (ice), ko (cow), ko (queue), mo (moor),
--  mo (maiden), ro (calm), so (sow) - where spelling is exactly the thing
--  worth practising, while keeping four-letter FUNCTION words like inte, till
--  and fran, where it is not. The axis is what kind of word it is, not how
--  long it is.
--
--  The view goes back to answering only "what does this word's DATA support".
--  Whether an exercise is WORTH asking for a given word is a curation
--  judgement, and it now lives in lexeme_exercise_eligibility, written by
--  ai_scripts/analyze_eligibility.py. That is also why the read paths moved
--  onto the table: the view cannot express a judgement, and should not try.

--changeset artgr:009-revert-assemble-length-rule splitStatements:false
CREATE OR REPLACE VIEW lexeme_eligibility_v AS
WITH word AS (
    SELECT l.id,
           l.lang,
           l.pos,
           l.gender,
           l.lemma,
           cf.form_type                                         AS citation_type,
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
    'What each word''s DATA can support, per language pair. Capability only - it does NOT say whether an exercise is worth asking for that word (see lexeme_exercise_eligibility), nor does it apply language_exercise_kind or list.allowed_exercises scoping.';

--rollback SELECT 1;
