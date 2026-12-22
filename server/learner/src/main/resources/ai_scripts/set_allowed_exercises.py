# -*- coding: utf-8 -*-
"""Set list.allowed_exercises for each catalog list, one list at a time.

allowed_exercises is EDITORIAL INTENT - what a curator permits for a list. It is
NOT capability: whether a given word can actually produce a kind is answered per
word by lexeme_exercise_eligibility, and the achievable union is computed on
demand for the catalog API (`practisedExercises`). The effective set a learner
sees is the intersection of three things:

    language_exercise_kind  INTERSECT  per-word eligibility  INTERSECT  this

DERIVED FROM THE LIST'S ACTUAL PART-OF-SPEECH COMPOSITION, not from current
capability. That distinction is the whole point. Writing today's achievable set
into this column would look identical right now and rot immediately: filling the
586 withheld verb paradigms widens what those words support, and a stored
snapshot would go on suppressing the new kinds forever.

Part of speech is safe to read where form coverage is not: a noun stays a noun
when its paradigm is filled in, so "does this list contain nouns" is a fact about
composition, stable over time - whereas "can this word do produce_form" is a fact
about data completeness and moves.

Catalog `main_word_types` is deliberately NOT used: it is approximate, the same
way approx_words is. It types "Food 8: Cooking" as `verb` while the list holds
two gendered nouns, which would suppress en_ett for words whose article is
exactly what a learner needs.

The rule, in one line: a list permits the form-based exercises only if it
contains words that are VOCABULARY; a list of pure grammatical machinery
permits translation and nothing else.

    translate                                   every list
    en_ett                                      lists containing nouns
    assemble / base_form /
    produce_form / multi_select                 lists containing a content class
                                                (noun, verb, adjective, adverb)

A pure function-word list (pronouns, prepositions, conjunctions, numerals,
interjections) therefore gets translate alone - which is also what per-word
curation already produces for those words. Intent and data agree today; the
point of recording intent is that it keeps agreeing when the data changes.

Resumable via `allowed_position` in ../dbs.yml.

Usage:
    python3 set_allowed_exercises.py            # process remaining lists
    python3 set_allowed_exercises.py --status   # report, write nothing
    python3 set_allowed_exercises.py --restart  # redo all
    python3 set_allowed_exercises.py --clear    # back to NULL (= permit everything)
"""
import csv, os, pathlib, re, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
RES = HERE.parent
DBS_YML = RES / "dbs.yml"
CATALOG = RES / "topic_list_catalog.csv"

CONTENT_TYPES = {"noun", "verb", "adjective", "adverb"}
FORM_KINDS = ["assemble", "base_form", "produce_form", "multi_select"]


def parse_target():
    m = re.search(r"jdbc:postgresql://([^:/]+):(\d+)/(\S+)", DBS_YML.read_text(encoding="utf-8"))
    if not m:
        sys.exit("could not find a postgres url in dbs.yml")
    return dict(host=m.group(1), port=m.group(2), db=m.group(3),
                user=os.environ.get("LEARNER_DB_USER", "myuser"),
                password=os.environ.get("LEARNER_DB_PASSWORD", "secret"))


T = parse_target()


def psql(args):
    env = dict(os.environ, PGPASSWORD=T["password"])
    return subprocess.run(["psql", "-h", T["host"], "-p", T["port"], "-U", T["user"],
                           "-d", T["db"], "-v", "ON_ERROR_STOP=1"] + args,
                          capture_output=True, text=True, env=env)


def query(sql):
    r = psql(["-At", "-F", "|", "-c", sql])
    if r.returncode != 0:
        sys.exit("query failed:\n" + r.stderr)
    return [l.split("|") for l in r.stdout.splitlines() if l.strip()]


def run(sql):
    r = psql(["-q", "-c", sql])
    if r.returncode != 0:
        sys.exit("statement failed:\n" + r.stderr)


def read_position():
    m = re.search(r"^allowed_position:\s*(\d+)\s*$", DBS_YML.read_text(encoding="utf-8"), re.M)
    return int(m.group(1)) if m else 0


def write_position(pos):
    text = DBS_YML.read_text(encoding="utf-8")
    if re.search(r"^allowed_position:\s*\d+[ \t]*$", text, re.M):
        text = re.sub(r"^allowed_position:\s*\d+[ \t]*$", "allowed_position: %d" % pos, text, flags=re.M)
    else:
        text = text.rstrip("\n") + "\n# Last list `no` processed by set_allowed_exercises.py.\nallowed_position: %d\n" % pos
    DBS_YML.write_text(text, encoding="utf-8")


def pos_in_list(no):
    rows = query("""
        select distinct l.pos from list_item li join lexeme l on l.id = li.lexeme_id
         where li.list_id = %d
    """ % no)
    return {r[0] for r in rows}


def intent_for(types):
    """The kinds a curator permits, from the list's part-of-speech composition."""
    kinds = ["translate"]
    if "noun" in types:
        kinds.append("en_ett")
    if types & CONTENT_TYPES:
        kinds += FORM_KINDS
    return sorted(kinds)


def status():
    rows = query("""
        select count(*) filter (where allowed_exercises is null),
               count(*) filter (where allowed_exercises is not null),
               count(*)
          from list where id between 1 and 204
    """)[0]
    print("  catalog lists: %s with allowed_exercises set, %s still NULL (of %s)" % (rows[1], rows[0], rows[2]))
    print("  allowed_position: %d" % read_position())
    for cnt, kinds in query("""
        select count(*), coalesce(array_to_string(allowed_exercises, ', '), '(null = permit all)')
          from list where id between 1 and 204 group by 2 order by 1 desc
    """):
        print("    %3s lists -> %s" % (cnt, kinds))


def main():
    if "--status" in sys.argv:
        status(); return
    if "--clear" in sys.argv:
        run("UPDATE list SET allowed_exercises = NULL WHERE id BETWEEN 1 AND 204")
        write_position(0)
        print("cleared: all catalog lists back to NULL (every registered kind permitted)")
        status(); return
    if "--restart" in sys.argv:
        write_position(0); print("allowed_position reset to 0")

    catalog = list(csv.DictReader(open(CATALOG, encoding="utf-8")))
    done = 0
    for row in catalog:
        no = int(row["no"])
        if no <= read_position():
            continue
        kinds = intent_for(pos_in_list(no))
        run("UPDATE list SET allowed_exercises = ARRAY[%s]::text[] WHERE id = %d"
            % (",".join("'%s'" % k for k in kinds), no))
        write_position(no)
        done += 1
        # What the learner will actually get, after intersecting with the data.
        eff = query("""
            select coalesce(string_agg(DISTINCT k, ', ' order by k), '(none)') from (
              select unnest(ARRAY(
                       SELECT unnest(coalesce(e.eligible, v.eligible))
                       INTERSECT SELECT lek.kind_code FROM language_exercise_kind lek
                                  WHERE lek.target_lang = l.target_lang
                       INTERSECT SELECT unnest(l.allowed_exercises)
                     )) k
                from list_item li join list l on l.id = li.list_id
                join lexeme_eligibility_v v on v.lexeme_id = li.lexeme_id and v.base_lang = 'en'
                left join lexeme_exercise_eligibility e on e.lexeme_id = li.lexeme_id and e.base_lang = 'en'
               where li.list_id = %d) s
        """ % no)[0][0]
        print("  [%3d/204] %-44s intent: %-58s -> effective: %s"
              % (no, row["name"][:44], ", ".join(kinds), eff))

    print("\nprocessed %d lists" % done)
    status()


if __name__ == "__main__":
    main()
