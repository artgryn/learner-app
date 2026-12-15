# -*- coding: utf-8 -*-
"""Chunk 1 (words_db.word ids 1-30) -> learner_db.

Per staging row: one sv lexeme (id = staging id, so freq_rank == id == the
rank in swedish_base_3000.txt), one POS-ALIGNED en lexeme, one translation
pair, and a full word_form paradigm on both sides.

Conventions applied (doc/app-info/Data/{lexeme,word_form}.md):
  pos        numeral -> 'number'; everything else carries over unchanged
             ('adjective', not 'adj').
  citation   sv noun = gender + lemma, sv verb = 'att ' + lemma, en verb =
             'to ' + lemma, otherwise the bare lemma.
  infl_class 'invariable' for indeclinables (preposition/conjunction/adverb/
             numeral), 'irregular' for the suppletive pronoun paradigms,
             'ZERO'/'regular' for the one noun.
  tema       irregular principal parts only; '{}' for everything rule-driven.
  form_type  'base' for indeclinables (open text, per word_form.md).
"""

# sv_id, lemma, pos, gender, infl_class, note, forms{}, en(lemma, pos, infl_class, note, forms{})
INVAR = "invariable"

def invariable(sv_id, lemma, pos, en_lemma, note=None, en_note=None):
    return dict(id=sv_id, lemma=lemma, pos=pos, gender=None, infl_class=INVAR,
                note=note, forms={"base": lemma},
                en=dict(lemma=en_lemma, pos=pos, infl_class=INVAR, note=en_note or note,
                        forms={"base": en_lemma}))

def pronoun(sv_id, lemma, forms, en_lemma, en_forms, note=None, en_note=None):
    return dict(id=sv_id, lemma=lemma, pos="pronoun", gender=None, infl_class="irregular",
                note=note, forms=forms, tema=forms,
                en=dict(lemma=en_lemma, pos="pronoun", infl_class="irregular", note=en_note or note,
                        forms=en_forms, tema=en_forms))

ROWS = [
    invariable(1,  "och",   "conjunction", "and"),
    invariable(2,  "i",     "preposition", "in"),
    invariable(3,  "att",   "conjunction", "that"),
    pronoun(4, "det",
            {"subject": "det", "object": "det", "possessive_c": "dess", "possessive_n": "dess", "possessive_pl": "dess"},
            "it", {"subject": "it", "object": "it"}),
    dict(id=5, lemma="som", pos="pronoun", gender=None, infl_class=INVAR,
         note="that, which", forms={"subject": "som"},
         en=dict(lemma="that", pos="pronoun", infl_class=INVAR, note="that, which",
                 forms={"subject": "that"})),
    dict(id=6, lemma="en", pos="number", gender="en", infl_class=INVAR, note="one (en-gender)",
         forms={"base": "en"},
         en=dict(lemma="one", pos="number", infl_class=INVAR, note=None, forms={"base": "one"})),
    invariable(7,  "på",    "preposition", "on"),
    invariable(8,  "av",    "preposition", "of"),
    invariable(9,  "för",   "preposition", "for"),
    invariable(10, "med",   "preposition", "with"),
    invariable(11, "till",  "preposition", "to"),
    pronoun(12, "den",
            {"subject": "den", "object": "den", "possessive_c": "dess", "possessive_n": "dess", "possessive_pl": "dess"},
            "it", {"subject": "it", "object": "it"}),
    pronoun(13, "de",
            {"subject": "de", "object": "dem", "possessive_c": "deras", "possessive_n": "deras", "possessive_pl": "deras"},
            "they", {"subject": "they", "object": "them"}),
    invariable(14, "inte",  "adverb",      "not"),
    invariable(15, "om",    "preposition", "about", note="about, if"),
    dict(id=16, lemma="ett", pos="number", gender="ett", infl_class=INVAR, note="one (ett-gender)",
         forms={"base": "ett"},
         en=dict(lemma="one", pos="number", infl_class=INVAR, note=None, forms={"base": "one"})),
    pronoun(17, "han",
            {"subject": "han", "object": "honom", "possessive_c": "hans", "possessive_n": "hans", "possessive_pl": "hans"},
            "he", {"subject": "he", "object": "him"}),
    invariable(18, "men",   "conjunction", "but"),
    pronoun(19, "jag",
            {"subject": "jag", "object": "mig", "possessive_c": "min", "possessive_n": "mitt", "possessive_pl": "mina"},
            "I", {"subject": "I", "object": "me"}),
    pronoun(20, "sig",
            {"object": "sig", "possessive_c": "sin", "possessive_n": "sitt", "possessive_pl": "sina"},
            "oneself", {"object": "oneself"},
            note="reflexive: oneself, himself, herself, itself, themselves"),
    invariable(21, "från",  "preposition", "from"),
    pronoun(22, "vi",
            {"subject": "vi", "object": "oss", "possessive_c": "vår", "possessive_n": "vårt", "possessive_pl": "våra"},
            "we", {"subject": "we", "object": "us"}),
    invariable(23, "så",    "adverb",      "so"),
    pronoun(24, "man",
            {"subject": "man", "object": "en", "possessive_c": "ens", "possessive_n": "ens", "possessive_pl": "ens"},
            "one", {"subject": "one", "object": "one"},
            note="generic 'one', 'you', 'people'", en_note="one (generic)"),
    invariable(25, "när",   "conjunction", "when"),
    dict(id=26, lemma="år", pos="noun", gender="ett", infl_class="ZERO", note=None,
         forms={"indef_sg": "år", "def_sg": "året", "indef_pl": "år", "def_pl": "åren"},
         en=dict(lemma="year", pos="noun", infl_class="regular", note=None,
                 forms={"sg": "year", "pl": "years"})),
    pronoun(27, "hon",
            {"subject": "hon", "object": "henne", "possessive_c": "hennes", "possessive_n": "hennes", "possessive_pl": "hennes"},
            "she", {"subject": "she", "object": "her"}),
    invariable(28, "under", "preposition", "under", note="under, during"),
    invariable(29, "också", "adverb",      "also"),
    invariable(30, "efter", "preposition", "after"),
]

LIST_ID = 1
LIST_NAME = "Swedish base 3000"
EN_ID_BASE = 100000   # en lexeme ids live above the sv block (sv id == staging id == freq_rank)

def citation(lang, lemma, pos, gender):
    if lang == "sv" and pos == "noun" and gender:
        return gender + " " + lemma
    if pos == "verb":
        return ("att " if lang == "sv" else "to ") + lemma
    return lemma

def q(v):
    if v is None:
        return "NULL"
    return "'" + str(v).replace("'", "''") + "'"

def jsonb(d):
    if not d:
        return "'{}'"
    body = ", ".join('"%s": "%s"' % (k, v.replace('"', '\\"')) for k, v in d.items())
    return "'{" + body + "}'"

out = []
w = out.append
w("-- Chunk 1: words_db.word ids 1-30 -> learner_db. Generated; idempotent.")
w("BEGIN;")
w("")
w("INSERT INTO list (id, name, target_lang, user_id, allowed_exercises) VALUES")
w("  (%d, %s, 'sv', NULL, NULL) ON CONFLICT (id) DO NOTHING;" % (LIST_ID, q(LIST_NAME)))
w("")

# --- Swedish lexemes (explicit id = staging id = freq_rank) ---
w("-- Swedish lexemes")
for r in ROWS:
    w("INSERT INTO lexeme (id, lang, lemma, citation, pos, gender, infl_class, tema, note, freq_rank) VALUES "
      "(%d, 'sv', %s, %s, %s, %s, %s, %s, %s, %d) ON CONFLICT (lang, lemma, pos) DO NOTHING;"
      % (r["id"], q(r["lemma"]), q(citation("sv", r["lemma"], r["pos"], r["gender"])), q(r["pos"]),
         q(r["gender"]), q(r["infl_class"]), jsonb(r.get("tema")), q(r["note"]), r["id"]))
w("")

# --- English lexemes, deduplicated on (lemma, pos) ---
en_index = {}
for r in ROWS:
    e = r["en"]
    en_index.setdefault((e["lemma"], e["pos"]), e)
w("-- English lexemes (POS-aligned partners; deduplicated on (lemma, pos))")
for i, ((lemma, pos), e) in enumerate(sorted(en_index.items()), start=1):
    e["_id"] = EN_ID_BASE + i
    w("INSERT INTO lexeme (id, lang, lemma, citation, pos, gender, infl_class, tema, note, freq_rank) VALUES "
      "(%d, 'en', %s, %s, %s, NULL, %s, %s, %s, NULL) ON CONFLICT (lang, lemma, pos) DO NOTHING;"
      % (e["_id"], q(lemma), q(citation("en", lemma, pos, None)), q(pos),
         q(e["infl_class"]), jsonb(e.get("tema")), q(e["note"])))
w("")

# --- word_form, both sides; resolve ids by (lang, lemma, pos) so a re-run that
#     hit ON CONFLICT above still attaches forms to the surviving lexeme ---
w("-- word_form paradigms")
def forms_sql(lang, lemma, pos, forms):
    for ft, form in forms.items():
        w("INSERT INTO word_form (lexeme_id, form_type, form) SELECT id, %s, %s FROM lexeme "
          "WHERE lang = '%s' AND lemma = %s AND pos = %s ON CONFLICT (lexeme_id, form_type) DO NOTHING;"
          % (q(ft), q(form), lang, q(lemma), q(pos)))
for r in ROWS:
    forms_sql("sv", r["lemma"], r["pos"], r["forms"])
for (lemma, pos), e in sorted(en_index.items()):
    forms_sql("en", lemma, pos, e["forms"])
w("")

# --- translation pairs (undirected, stored once with lexeme_a < lexeme_b) ---
w("-- translation pairs (CHECK lexeme_a < lexeme_b)")
for r in ROWS:
    e = r["en"]
    w("INSERT INTO translation (lexeme_a, lexeme_b) SELECT least(s.id, t.id), greatest(s.id, t.id) "
      "FROM lexeme s, lexeme t WHERE s.lang = 'sv' AND s.lemma = %s AND s.pos = %s "
      "AND t.lang = 'en' AND t.lemma = %s AND t.pos = %s ON CONFLICT DO NOTHING;"
      % (q(r["lemma"]), q(r["pos"]), q(e["lemma"]), q(e["pos"])))
w("")

# --- list membership: position = frequency rank ---
w("-- list_item (position = frequency rank)")
for r in ROWS:
    w("INSERT INTO list_item (list_id, lexeme_id, position) SELECT %d, id, %d FROM lexeme "
      "WHERE lang = 'sv' AND lemma = %s AND pos = %s ON CONFLICT (list_id, lexeme_id) DO NOTHING;"
      % (LIST_ID, r["id"], q(r["lemma"]), q(r["pos"])))
w("")

# --- explicit ids do not advance a GENERATED BY DEFAULT identity ---
w("-- Explicit ids do not advance the identity sequences; bump them so the next")
w("-- default-generated id cannot collide (seed_schema.sql documents the same trap).")
w("SELECT setval(pg_get_serial_sequence('lexeme', 'id'), (SELECT max(id) FROM lexeme));")
w("SELECT setval(pg_get_serial_sequence('list', 'id'), (SELECT max(id) FROM list));")
w("")
w("COMMIT;")

import pathlib
pathlib.Path(__file__).resolve().parent.joinpath("chunk1.sql").write_text("\n".join(out) + "\n", encoding="utf-8")
print("rows=%d  en_lexemes=%d  forms_sv=%d  forms_en=%d" % (
    len(ROWS), len(en_index),
    sum(len(r["forms"]) for r in ROWS),
    sum(len(e["forms"]) for e in en_index.values())))
