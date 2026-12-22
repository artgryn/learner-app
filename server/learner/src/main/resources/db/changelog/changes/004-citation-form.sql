--liquibase formatted sql

--  Citation form per (language, part of speech) - which form_type is the
--  dictionary/headword form.
--
--  Replaces the hardcoded nine-entry Map in CitationFormResolver. It is not a
--  cosmetic move: base_form and produce_form are only offered when a (lang,
--  pos) HAS a citation convention, because without one every form counts as
--  non-citation and the prompt can display the very answer it asks for. That
--  rule was previously unreachable from SQL, so the eligibility view could not
--  express it either.
--
--  Uninflected parts of speech (adverb, preposition, conjunction,
--  interjection) deliberately get NO row: they have no paradigm to single a
--  citation form out of. Their absence is the rule, not missing data.

--changeset artgr:004-citation-form
CREATE TABLE citation_form (
    lang      char(2) NOT NULL REFERENCES language (code),
    pos       text    NOT NULL,
    form_type text    NOT NULL,
    PRIMARY KEY (lang, pos)
);

COMMENT ON TABLE citation_form IS
    'Which form_type is the citation (headword) form for a (lang, pos). No row = no citation convention, which makes base_form and produce_form inapplicable.';

INSERT INTO citation_form (lang, pos, form_type) VALUES
    ('sv', 'noun',      'indef_sg'),
    ('sv', 'verb',      'infinitive'),
    ('sv', 'pronoun',   'subject'),
    ('sv', 'number',    'base'),
    ('sv', 'adjective', 'utrum'),
    ('en', 'noun',      'sg'),
    ('en', 'verb',      'infinitive'),
    ('en', 'pronoun',   'subject'),
    ('en', 'adjective', 'base');

--rollback DROP TABLE IF EXISTS citation_form;
