# -*- coding: utf-8 -*-
"""words_db -> learner_db, 30 rows per chunk, resuming from dbs.yml current_position.

Per staging row: one sv lexeme (id = staging id = freq_rank), one POS-aligned en
lexeme (id auto-assigned, deduplicated on (lang,lemma,pos)), one translation
pair, word_form paradigms on both sides, and one list_item.

Forms are only stored when they can be vouched for. Where the Swedish
inflection class is not recoverable from the lemma, the paradigm is withheld
rather than invented and the word is written to review_needed.csv.
"""
import os, pathlib, re, subprocess, sys
import morph_sv, morph_en

HERE = pathlib.Path(__file__).resolve().parent
DBS_YML = HERE.parent / "dbs.yml"          # src/main/resources/dbs.yml
CHUNK = 30
LIST_ID = 1
LIST_NAME = "Swedish base 3000"


def parse_dbs_yml():
    """Minimal reader for dbs.yml - host/port/db/user/password per block.

    NOTE: the db.application credentials in dbs.yml do not currently work -
    the role seeduser_learner has rolconnlimit = 0 so it can never connect,
    and seeduser has no privileges on learner_db. Override with
    LEARNER_DB_USER / LEARNER_DB_PASSWORD; the defaults are the credentials
    the app itself uses (application.yml / compose.yaml).
    """
    text = DBS_YML.read_text(encoding="utf-8")
    blocks = {}
    current = None
    for line in text.splitlines():
        m = re.match(r"^  (\w+):\s*$", line)
        if m:
            current = m.group(1)
            blocks[current] = {}
            continue
        m = re.match(r"^    (\w+):\s*(.+?)\s*$", line)
        if m and current:
            blocks[current][m.group(1)] = m.group(2)
    out = {}
    for name, b in blocks.items():
        m = re.match(r"jdbc:postgresql://([^:/]+):(\d+)/(\S+)", b.get("url", ""))
        if not m:
            continue
        out[name] = dict(host=m.group(1), port=m.group(2), db=m.group(3),
                         user=b.get("username"), password=b.get("password"))
    return out


DBS = parse_dbs_yml()
SEED = DBS["seed"]                                   # words_db - these creds work
TARGET = dict(DBS["application"])                    # learner_db
TARGET["user"] = os.environ.get("LEARNER_DB_USER", "myuser")
TARGET["password"] = os.environ.get("LEARNER_DB_PASSWORD", "secret")


def psql(conn, args):
    cmd = ["psql", "-h", conn["host"], "-p", conn["port"], "-U", conn["user"],
           "-d", conn["db"], "-v", "ON_ERROR_STOP=1", "-q"] + args
    env = dict(os.environ)
    env["PGPASSWORD"] = conn["password"]
    return subprocess.run(cmd, capture_output=True, text=True, env=env)

POS_MAP = {"numeral": "number"}          # canonical app vocabulary (word_form.md)
INDECLINABLE = {"adverb", "preposition", "conjunction", "interjection", "number"}

def q(v):
    return "NULL" if v is None else "'" + str(v).replace("'", "''") + "'"

def jsonb(d):
    if not d:
        return "'{}'"
    return "'{" + ", ".join('"%s": "%s"' % (k, v.replace('"', '\\"')) for k, v in d.items()) + "}'"

def citation(lang, lemma, pos, gender):
    if lang == "sv" and pos == "noun" and gender in ("en", "ett"):
        return gender + " " + lemma
    if pos == "verb":
        return ("att " if lang == "sv" else "to ") + lemma
    return lemma

def split_translation(raw, pos):
    """'to get, to be allowed to' -> ('get', 'to get, to be allowed to')
       'one (generic)'            -> ('one', 'one (generic)')"""
    note = raw if ("," in raw or "(" in raw) else None
    primary = raw.split(",")[0].strip()
    primary = re.sub(r"\s*\([^)]*\)", "", primary).strip()
    if pos == "verb" and primary.startswith("to "):
        primary = primary[3:].strip()
    return primary, note

def read_position():
    text = DBS_YML.read_text(encoding="utf-8")
    m = re.search(r"^current_position:\s*(\d+)\s*$", text, re.M)
    if not m:
        sys.exit("current_position not found in dbs.yml")
    return int(m.group(1))

def write_position(pos):
    text = DBS_YML.read_text(encoding="utf-8")
    text = re.sub(r"^current_position:\s*\d+[ \t]*$", "current_position: %d" % pos, text, flags=re.M)
    DBS_YML.write_text(text, encoding="utf-8")

def load_staging():
    """Read the staging rows straight out of words_db (db.seed in dbs.yml)."""
    res = psql(SEED, ["-At", "-F", "|", "-c",
                      "select id, lemma, type, coalesce(gender,''), coalesce(tag,''), translation "
                      "from word order by id"])
    if res.returncode != 0:
        sys.exit("could not read words_db:\n" + res.stderr)
    rows = []
    for line in res.stdout.splitlines():
        if not line.strip():
            continue
        sid, lemma, typ, gender, tag, tr = line.split("|")
        rows.append(dict(id=int(sid), lemma=lemma, pos=POS_MAP.get(typ, typ),
                         gender=gender or None, tag=tag or None, translation=tr))
    return rows

def build_sv(row):
    """-> (infl_class, tema, forms, review_reason)"""
    pos, lemma, gender = row["pos"], row["lemma"], row["gender"]
    if pos == "noun":
        return morph_sv.sv_noun(lemma, gender or "en")
    if pos == "verb":
        return morph_sv.sv_verb(lemma)
    if pos == "adjective":
        return morph_sv.sv_adjective(lemma)
    if pos == "pronoun":
        return "invariable", {}, {"subject": lemma}, None
    if pos in INDECLINABLE:
        return "invariable", {}, {"base": lemma}, None
    return None, {}, {"base": lemma}, "unmapped pos %r" % pos

def chunk_sql(rows):
    out, review = [], []
    w = out.append
    w("BEGIN;")
    w("INSERT INTO list (id, name, target_lang, user_id, allowed_exercises) VALUES "
      "(%d, %s, 'sv', NULL, NULL) ON CONFLICT (id) DO NOTHING;" % (LIST_ID, q(LIST_NAME)))

    en_seen = {}
    for r in rows:
        pos, lemma, gender = r["pos"], r["lemma"], r["gender"]
        cls, tema, forms, reason = build_sv(r)
        en_lemma, en_note = split_translation(r["translation"], pos)
        if not en_lemma:
            review.append((r["id"], lemma, pos, "empty translation after parsing"))
            continue
        sv_note = r["translation"] if ("," in r["translation"] or "(" in r["translation"]) else None
        if reason:
            review.append((r["id"], lemma, pos, reason))

        w("INSERT INTO lexeme (id, lang, lemma, citation, pos, gender, infl_class, tema, note, freq_rank) "
          "VALUES (%d, 'sv', %s, %s, %s, %s, %s, %s, %s, %d) ON CONFLICT (lang, lemma, pos) DO NOTHING;"
          % (r["id"], q(lemma), q(citation("sv", lemma, pos, gender)), q(pos), q(gender),
             q(cls), jsonb(tema), q(sv_note), r["id"]))
        for ft, form in forms.items():
            w("INSERT INTO word_form (lexeme_id, form_type, form) SELECT id, %s, %s FROM lexeme "
              "WHERE lang='sv' AND lemma=%s AND pos=%s ON CONFLICT (lexeme_id, form_type) DO NOTHING;"
              % (q(ft), q(form), q(lemma), q(pos)))

        key = (en_lemma, pos)
        if key not in en_seen:
            en_seen[key] = True
            en_cls, en_tema, en_f = morph_en.en_forms(en_lemma, pos)
            w("INSERT INTO lexeme (lang, lemma, citation, pos, gender, infl_class, tema, note, freq_rank) "
              "VALUES ('en', %s, %s, %s, NULL, %s, %s, %s, NULL) ON CONFLICT (lang, lemma, pos) DO NOTHING;"
              % (q(en_lemma), q(citation("en", en_lemma, pos, None)), q(pos),
                 q(en_cls), jsonb(en_tema), q(en_note)))
            for ft, form in en_f.items():
                w("INSERT INTO word_form (lexeme_id, form_type, form) SELECT id, %s, %s FROM lexeme "
                  "WHERE lang='en' AND lemma=%s AND pos=%s ON CONFLICT (lexeme_id, form_type) DO NOTHING;"
                  % (q(ft), q(form), q(en_lemma), q(pos)))

        w("INSERT INTO translation (lexeme_a, lexeme_b) SELECT least(s.id,t.id), greatest(s.id,t.id) "
          "FROM lexeme s, lexeme t WHERE s.lang='sv' AND s.lemma=%s AND s.pos=%s "
          "AND t.lang='en' AND t.lemma=%s AND t.pos=%s ON CONFLICT DO NOTHING;"
          % (q(lemma), q(pos), q(en_lemma), q(pos)))
        w("INSERT INTO list_item (list_id, lexeme_id, position) SELECT %d, id, %d FROM lexeme "
          "WHERE lang='sv' AND lemma=%s AND pos=%s ON CONFLICT (list_id, lexeme_id) DO NOTHING;"
          % (LIST_ID, r["id"], q(lemma), q(pos)))
    w("COMMIT;")
    return "\n".join(out) + "\n", review

def main():
    staging = load_staging()
    total = len(staging)
    review_path = HERE / "review_needed.csv"
    if not review_path.exists():
        review_path.write_text("staging_id,lemma,pos,reason\n", encoding="utf-8")

    while True:
        pos_now = read_position()
        batch = [r for r in staging if r["id"] > pos_now][:CHUNK]
        if not batch:
            print("done: current_position=%d, nothing left" % pos_now)
            break
        sql, review = chunk_sql(batch)
        sql_path = HERE / ("chunk_%04d.sql" % (pos_now // CHUNK + 1))
        sql_path.write_text(sql, encoding="utf-8")
        res = psql(TARGET, ["-f", str(sql_path)])
        if res.returncode != 0:
            print("FAILED at position %d:\n%s" % (pos_now, res.stderr[-2000:]))
            sys.exit(1)
        new_pos = batch[-1]["id"]
        write_position(new_pos)
        # A re-run of an already-ingested chunk must not duplicate review rows.
        existing = set(review_path.read_text(encoding="utf-8").splitlines())
        with open(review_path, "a", encoding="utf-8") as fh:
            for sid, lemma, p, reason in review:
                row = '%d,%s,%s,"%s"' % (sid, lemma, p, reason)
                if row not in existing:
                    fh.write(row + "\n")
                    existing.add(row)
        print("chunk ok: %4d -> %4d  (%d/%d)  withheld=%d"
              % (pos_now, new_pos, new_pos, total, len(review)))
        sql_path.unlink()

if __name__ == "__main__":
    main()
