# -*- coding: utf-8 -*-
"""Curate per-word exercise applicability into lexeme_exercise_eligibility.

Swedish only for now. Walks sv lexemes in id order, 50 at a time, resuming from
dbs.yml current_position - sv lexeme.id == freq_rank == the staging id, so the
id IS the word index and no separate cursor is needed.

WHAT IT WRITES: one row per (lexeme_id, base_lang) holding the kinds that word
should actually be asked. Two steps per word:

  1. CAPABILITY - read what the word's data supports from lexeme_eligibility_v.
     Never reimplemented here: the view is the SQL authority that must agree
     with each ExerciseBuilder.supports(), and computing the same predicates
     twice is how the two drift apart.

  2. JUDGEMENT - drop kinds that are supported but pointless for THIS word.
     Today that is `assemble` on grammar words. Assembling "ko" (cow) or "by"
     (village) from their letters practises spelling; assembling "och", "jag"
     or "din" practises nothing, because the word is machinery rather than
     vocabulary. Note this is NOT a length rule - that gets it backwards,
     excluding two-letter content nouns (ko, by, ed, fe, hy, is, mo, ro, so)
     while keeping four-letter function words (inte, till, fran).

RAW APPLICABILITY, NOT THE EFFECTIVE SET: no intersection with
language_exercise_kind or list.allowed_exercises happens here. Those are
caller-side filters (a word's effective kinds differ per list), so the snapshot
stores what the WORD can support and nothing narrower.

WHY CHUNKED AT ALL: a full rebuild measures ~49 ms for 3,001 words, so chunking
buys nothing in runtime - it buys a resumable, inspectable run against a table
that other processes read, and lets a partial run be reviewed before continuing.

WHY IT IS SAFE TO RUN NOW: applicability depends on the same-pos distractor pool
as well as the word itself, so computing it while a language is still being
ingested records "ineligible" for early words and never revisits them. All 3,001
sv lexemes are already ingested, so the pool is complete and the answers are
final.

SHARED COUNTER: current_position is also run_chunks.py's resume cursor. Both are
idempotent (that one ON CONFLICT DO NOTHING, this one DO UPDATE), so sharing it
cannot corrupt data - but do not interleave the two scripts, or each will skip
work the other has "already passed".

Usage:
    python3 analyze_eligibility.py            # process every remaining chunk
    python3 analyze_eligibility.py --status   # report coverage, write nothing
    python3 analyze_eligibility.py --restart  # reset the counter to 0 first
"""
import os, pathlib, re, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
DBS_YML = HERE.parent / "dbs.yml"          # src/main/resources/dbs.yml
CHUNK = 50
TARGET_LANG = "sv"
# The base languages to snapshot against. translate and assemble need a
# translation partner in the LEARNER'S base language, which is why the table is
# keyed by base_lang at all. Only en->sv exists today; extend this list when a
# second pair is configured (app.language-pairs in application.yml).
BASE_LANGS = ["en"]

# --- the judgement, step 2 ----------------------------------------------------
# Parts of speech that are VOCABULARY: a learner acquires them one word at a
# time and spelling them is part of knowing them. assemble stays.
CONTENT_POS = {"noun", "verb", "adjective"}

# Parts of speech that are GRAMMAR: small closed classes used structurally.
# Spelling "och" or "jag" is not the skill being taught, so assemble goes.
FUNCTION_POS = {"pronoun", "conjunction", "preposition", "number"}

# Genuinely mixed classes. Swedish adverbs run from "nu"/"inte"/"da" (grammar)
# to "plotsligt"/"naturligtvis"/"formodligen" (vocabulary); interjections from
# "ja"/"oj"/"hm" to "forlat"/"ursakta"/"grattis". Here, and only here, length is
# a reasonable proxy for which end a word sits at - a 5+ letter adverb is
# essentially always the derived, learnable kind.
MIXED_POS = {"adverb", "interjection"}
MIXED_MIN_LENGTH = 5

# Kinds removed by judgement rather than by capability. Kept narrow on purpose:
# every other kind is already gated by data (en_ett needs a gender, produce_form
# needs a paradigm), so there is nothing to second-guess.
JUDGEMENT_KINDS = {"assemble"}


def judge(lemma, pos, capability):
    """Return (kept_kinds, dropped_kinds) for one word."""
    kept, dropped = [], []
    for kind in capability:
        if kind in JUDGEMENT_KINDS and not worth_asking(kind, lemma, pos):
            dropped.append(kind)
        else:
            kept.append(kind)
    return kept, dropped


def worth_asking(kind, lemma, pos):
    if kind != "assemble":
        return True
    if pos in CONTENT_POS:
        return True
    if pos in FUNCTION_POS:
        return False
    if pos in MIXED_POS:
        return len(lemma) >= MIXED_MIN_LENGTH
    # Unknown pos: keep it. Over-offering is recoverable, silently dropping a
    # whole word class is not.
    return True


def parse_dbs_yml():
    """Minimal reader for dbs.yml - host/port/db/user/password per block.

    NOTE: the db.application credentials in dbs.yml do not work - the role
    seeduser_learner has rolconnlimit = 0 so it can never connect. Override with
    LEARNER_DB_USER / LEARNER_DB_PASSWORD; the defaults are the credentials the
    app itself uses (application.yml / compose.yaml).
    """
    text = DBS_YML.read_text(encoding="utf-8")
    blocks, current = {}, None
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
TARGET = dict(DBS["application"])
TARGET["user"] = os.environ.get("LEARNER_DB_USER", "myuser")
TARGET["password"] = os.environ.get("LEARNER_DB_PASSWORD", "secret")


def psql(args, stdin=None):
    env = dict(os.environ, PGPASSWORD=TARGET["password"] or "")
    return subprocess.run(
        ["psql", "-h", TARGET["host"], "-p", TARGET["port"],
         "-U", TARGET["user"], "-d", TARGET["db"], "-v", "ON_ERROR_STOP=1"] + args,
        input=stdin, capture_output=True, text=True, env=env)


def query(sql):
    res = psql(["-At", "-F", "|", "-c", sql])
    if res.returncode != 0:
        sys.exit("query failed:\n" + res.stderr)
    return [line.split("|") for line in res.stdout.splitlines() if line.strip()]


def read_position():
    m = re.search(r"^current_position:\s*(\d+)\s*$", DBS_YML.read_text(encoding="utf-8"), re.M)
    if not m:
        sys.exit("current_position not found in dbs.yml")
    return int(m.group(1))


def write_position(pos):
    text = DBS_YML.read_text(encoding="utf-8")
    text = re.sub(r"^current_position:\s*\d+[ \t]*$", "current_position: %d" % pos, text, flags=re.M)
    DBS_YML.write_text(text, encoding="utf-8")


def preflight():
    """Fail loudly rather than writing a snapshot nobody can trust."""
    missing = query("""
        select count(*) from information_schema.views
         where table_schema = 'public' and table_name = 'lexeme_eligibility_v'
    """)
    if missing[0][0] != "1":
        sys.exit("lexeme_eligibility_v is missing - run the Liquibase changelog first")
    words = int(query("select count(*) from lexeme where lang = '%s'" % TARGET_LANG)[0][0])
    if words == 0:
        sys.exit("no %s lexemes to analyse" % TARGET_LANG)
    return words


def status():
    total = int(query("select count(*) from lexeme where lang = '%s'" % TARGET_LANG)[0][0])
    for base in BASE_LANGS:
        done = int(query("""
            select count(*) from lexeme_exercise_eligibility e
              join lexeme l on l.id = e.lexeme_id
             where l.lang = '%s' and e.base_lang = '%s'
        """ % (TARGET_LANG, base))[0][0])
        print("  base=%s: %d / %d words snapshotted (%.0f%%)"
              % (base, done, total, 100.0 * done / total if total else 0))
    print("  current_position: %d" % read_position())
    rows = query("""
        select cardinality(eligible), count(*)
          from lexeme_exercise_eligibility e
          join lexeme l on l.id = e.lexeme_id
         where l.lang = '%s'
         group by 1 order by 1
    """ % TARGET_LANG)
    if rows:
        print("  kinds per word:")
        for n, c in rows:
            print("    %s kinds -> %s words" % (n, c))


def process_chunk(after, base):
    """Analyse and curate the next CHUNK words after `after`.

    Returns (count, max_id, summary, dropped_examples).
    """
    rows = query("""
        select l.id, l.lemma, l.pos, coalesce(array_to_string(v.eligible, ','), '')
          from lexeme l
          join lexeme_eligibility_v v
            on v.lexeme_id = l.id and v.base_lang = '%s'
         where l.lang = '%s' and l.id > %d
         order by l.id limit %d
    """ % (base, TARGET_LANG, after, CHUNK))
    if not rows:
        return 0, after, "", []

    values, dropped_examples, kept_hist = [], [], {}
    for lexeme_id, lemma, pos, eligible_csv in rows:
        capability = [k for k in eligible_csv.split(",") if k]
        kept, dropped = judge(lemma, pos, capability)
        if dropped:
            dropped_examples.append("%s(%s): -%s" % (lemma, pos, "/".join(dropped)))
        kept_hist[len(kept)] = kept_hist.get(len(kept), 0) + 1
        array_literal = "ARRAY[%s]::text[]" % ",".join("'%s'" % k for k in kept) if kept else "ARRAY[]::text[]"
        values.append("(%s, '%s', %s, now())" % (lexeme_id, base, array_literal))

    res = psql(["-q", "-c", """
        INSERT INTO lexeme_exercise_eligibility (lexeme_id, base_lang, eligible, computed_at)
        VALUES %s
        ON CONFLICT (lexeme_id, base_lang)
        DO UPDATE SET eligible = EXCLUDED.eligible, computed_at = now();
    """ % ",\n               ".join(values)])
    if res.returncode != 0:
        sys.exit("chunk starting after %d failed:\n%s" % (after, res.stderr))

    summary = ", ".join("%d kinds x%d" % (n, c) for n, c in sorted(kept_hist.items()))
    return len(rows), max(int(r[0]) for r in rows), summary, dropped_examples


def main():
    if "--status" in sys.argv:
        status()
        return
    total = preflight()
    if "--restart" in sys.argv:
        write_position(0)
        print("current_position reset to 0")

    for base in BASE_LANGS:
        print("analysing %s words, base=%s, %d per chunk" % (TARGET_LANG, base, CHUNK))
        total_dropped = 0
        while True:
            after = read_position()
            count, last_id, summary, dropped = process_chunk(after, base)
            if count == 0:
                print("  done: nothing left after id %d" % after)
                break
            write_position(last_id)
            total_dropped += len(dropped)
            line = "  ids %d..%d  %d words  %s" % (after + 1, last_id, count, summary)
            if dropped:
                shown = ", ".join(dropped[:4])
                more = " (+%d more)" % (len(dropped) - 4) if len(dropped) > 4 else ""
                line += "\n      dropped: %s%s" % (shown, more)
            print(line)
        print("  %d words had an exercise removed by judgement" % total_dropped)
        # Each base language restarts the walk; the counter tracks the word
        # index, not the (word, base) pair.
        if base != BASE_LANGS[-1]:
            write_position(0)

    print("\nresult:")
    status()


if __name__ == "__main__":
    main()
