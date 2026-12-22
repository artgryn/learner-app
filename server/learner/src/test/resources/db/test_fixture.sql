-- =============================================================
--  test_fixture.sql — the dataset every @SpringBootTest asserts against.
--
--  Loaded into learner_test_db (NOT the dev DB) by the "test" profile, after
--  01_schema.sql has dropped and recreated the schema — see
--  src/test/resources/application-test.yml.
--
--  This is deliberately tiny and hand-checked: "ett hus", "att gå", "jag"
--  (sv+en), one unrestricted curated list, one themed en/ett list, and the
--  demo account enrolled with ZERO progress — so every word is "not started"
--  and gets its introduce card on the very first derived session.
--
--  The tests hard-code ids and counts from this file (list 1 = 3 words,
--  list 2 = 1 word + allowed_exercises {en_ett,translate}, account 1
--  enrolled in list 1). Change anything here and the controller tests move
--  with it. It was the old main/resources/db/02_seed.sql, kept alive here
--  as a test fixture after the production seeds split into seed_base.sql +
--  seed_first50.sql.
-- =============================================================
BEGIN;

-- ---------- languages ----------
-- language rows are reference data seeded by changeset 002-language-reference-data;
-- kept here as a no-op so the fixture still reads as a complete dataset.
INSERT INTO language (code, name) VALUES ('sv','Swedish'), ('en','English')
ON CONFLICT (code) DO NOTHING;

-- ---------- lexemes ----------
INSERT INTO lexeme (id, lang, lemma, pos, gender, infl_class, tema, note, freq_rank) VALUES
  (1,'sv','hus','noun','ett','ZERO','{}', NULL, 600);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, tema, note, freq_rank) VALUES
  (3,'sv','gå','verb','strong',
   '{"present":"går","preteritum":"gick","supine":"gått","present_participle":"gående","past_participle":"gången"}',
   'to go, to walk', 80);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, note, freq_rank) VALUES
  (5,'sv','jag','pronoun','irregular','I (subject form)', 5);
INSERT INTO lexeme (id, lang, lemma, pos, freq_rank) VALUES (2,'en','house','noun', 500);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, tema, freq_rank) VALUES
  (4,'en','go','verb','irregular',
   '{"present_3sg":"goes","preteritum":"went","supine":"gone","present_participle":"going"}', 40);
INSERT INTO lexeme (id, lang, lemma, pos, freq_rank) VALUES (6,'en','I','pronoun', 3);

-- ---------- word forms ----------
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (1,'indef_sg','hus'), (1,'def_sg','huset'), (1,'indef_pl','hus'), (1,'def_pl','husen');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (3,'infinitive','gå'), (3,'present','går'), (3,'preteritum','gick'),
  (3,'supine','gått'), (3,'imperative','gå'),
  (3,'present_participle','gående'), (3,'past_participle','gången');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (5,'subject','jag'), (5,'object','mig'),
  (5,'possessive_c','min'), (5,'possessive_n','mitt'), (5,'possessive_pl','mina');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (2,'sg','house'), (2,'pl','houses');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (4,'infinitive','go'), (4,'present_3sg','goes'), (4,'preteritum','went'),
  (4,'supine','gone'), (4,'present_participle','going');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (6,'subject','I'), (6,'object','me');

-- ---------- translations (undirected, a < b) ----------
INSERT INTO translation (lexeme_a, lexeme_b) VALUES (1,2), (3,4), (5,6);

-- ---------- same-pos siblings (distractor pool, in NO list) ----------
-- ExerciseGenerator.eligibleTypes() refuses `translate`/`base_form`/
-- `multi_select` for a word whose same-pos pool is empty, rather than
-- degrading to a one-option "choice". With only hus/gå/jag and their
-- partners, every pos is a population of one, so each word qualified for
-- `assemble` alone - one exercise per word instead of the configured two,
-- which in turn left the round-robin in SessionService.interleave() with a
-- single non-empty word at the tail and forced two hus exercises adjacent.
-- These pairs restore the invariant the generator documents ("every lexeme
-- has a translation whose partner has a same-pos sibling") with one sibling
-- per pos per language. They belong to no list, so they never appear as
-- session words or change any list's word count - they exist only to be
-- drawn as distractors.
INSERT INTO lexeme (id, lang, lemma, pos, gender, infl_class, tema, note, freq_rank) VALUES
  (7,'sv','bil','noun','en','AR','{}', NULL, 610);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, tema, note, freq_rank) VALUES
  (9,'sv','springa','verb','weak',
   '{"present":"springer","preteritum":"sprang","supine":"sprungit"}',
   'to run', 90);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, note, freq_rank) VALUES
  (11,'sv','du','pronoun','irregular','you (subject form)', 8);
INSERT INTO lexeme (id, lang, lemma, pos, freq_rank) VALUES (8,'en','car','noun', 510);
INSERT INTO lexeme (id, lang, lemma, pos, infl_class, tema, freq_rank) VALUES
  (10,'en','run','verb','irregular',
   '{"present_3sg":"runs","preteritum":"ran","supine":"run","present_participle":"running"}', 50);
INSERT INTO lexeme (id, lang, lemma, pos, freq_rank) VALUES (12,'en','you','pronoun', 6);

INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (7,'indef_sg','bil'), (7,'def_sg','bilen'), (7,'indef_pl','bilar'), (7,'def_pl','bilarna');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (9,'infinitive','springa'), (9,'present','springer'), (9,'preteritum','sprang'),
  (9,'supine','sprungit'), (9,'imperative','spring');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (11,'subject','du'), (11,'object','dig'),
  (11,'possessive_c','din'), (11,'possessive_n','ditt'), (11,'possessive_pl','dina');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (8,'sg','car'), (8,'pl','cars');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (10,'infinitive','run'), (10,'present_3sg','runs'), (10,'preteritum','ran'),
  (10,'supine','run'), (10,'present_participle','running');
INSERT INTO word_form (lexeme_id, form_type, form) VALUES
  (12,'subject','you'), (12,'object','you');

INSERT INTO translation (lexeme_a, lexeme_b) VALUES (7,8), (9,10), (11,12);

-- ---------- lists ----------
INSERT INTO list (id, name, target_lang, user_id, allowed_exercises) VALUES
  (1, 'Swedish Basics', 'sv', NULL, NULL);
INSERT INTO list_item (list_id, lexeme_id, position) VALUES
  (1, 5, 1), (1, 3, 2), (1, 1, 3);
INSERT INTO list (id, name, target_lang, user_id, allowed_exercises) VALUES
  (2, 'En/Ett Nouns', 'sv', NULL, '{en_ett,translate}');
INSERT INTO list_item (list_id, lexeme_id, position) VALUES
  (2, 1, 1);

-- ============================= USER SAMPLE =============================
-- account no longer carries base_lang
INSERT INTO account (id, email, name, ui_lang, learn_base_lang, learn_target_lang, status)
  VALUES (1, 'demo@example.com', 'Demo', 'en', 'en', 'sv', 'free');

-- enrollment carries the taught-from language (learn sv list FROM en)
-- no list_progress / sessions / attempt rows: a fresh enrollment starts
-- with every word "not started" (no list_progress row = gets an intro card).
INSERT INTO user_list (user_id, list_id, base_lang, status) VALUES
  (1, 1, 'en', 'active');

-- ---------- reset identity sequences ----------
SELECT setval(pg_get_serial_sequence('lexeme','id'),   (SELECT max(id) FROM lexeme));
SELECT setval(pg_get_serial_sequence('list','id'),     (SELECT max(id) FROM list));
SELECT setval(pg_get_serial_sequence('account','id'),  (SELECT max(id) FROM account));

COMMIT;
