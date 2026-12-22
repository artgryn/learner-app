# -*- coding: utf-8 -*-
"""topic_list_catalog.csv -> the `list` table, one list at a time.

Each catalog row becomes one `list` row (name, description, topic_group), and
its words come from topic_list_words.csv, which maps list_no -> lexeme_id +
position. The catalog itself carries no words; the two files are joined on
list_no.

ID MAPPING: catalog `no` becomes `list.id` directly, so list 42 in the DB is
list 42 in the CSV and in every doc. Same convention as lexeme.id = freq_rank -
ids stay traceable to their source rather than being an opaque sequence.

THE BASE-3000 LIST IS MOVED, NOT DELETED. `list` id 1 is occupied by the
"Swedish base 3000" fixture (all 3,001 words in frequency order), which would
collide with catalog list 1. It is relocated to id 9999 with its list_items
repointed - nothing is destroyed, and it stays available as a test fixture.

RESUMABLE via `catalog_position` in ../dbs.yml - the last catalog `no` loaded.
A SEPARATE key from `current_position` on purpose: that one is already shared
between run_chunks.py and analyze_eligibility.py, and a third process on the
same counter would make "where am I" unanswerable.

Re-running is safe: each list is written with ON CONFLICT DO UPDATE and its
items are replaced wholesale, so a rewind re-loads rather than duplicating.

Usage:
    python3 load_catalog.py            # load every remaining list
    python3 load_catalog.py --status   # report what is loaded, write nothing
    python3 load_catalog.py --restart  # reset the counter and reload all
"""
import csv, os, pathlib, re, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
RES = HERE.parent                                  # src/main/resources
DBS_YML = RES / "dbs.yml"
CATALOG = RES / "topic_list_catalog.csv"
WORDS = RES / "topic_list_words.csv"
TARGET_LANG = "sv"
BASE_3000_NEW_ID = 9999


def parse_dbs_yml():
    """host/port/db out of db.application's url. The username/password there do
    not work (seeduser_learner has rolconnlimit = 0); we use the credentials the
    app itself uses, overridable by env."""
    text = DBS_YML.read_text(encoding="utf-8")
    m = re.search(r"jdbc:postgresql://([^:/]+):(\d+)/(\S+)", text)
    if not m:
        sys.exit("could not find a postgres url in dbs.yml")
    return dict(host=m.group(1), port=m.group(2), db=m.group(3),
                user=os.environ.get("LEARNER_DB_USER", "myuser"),
                password=os.environ.get("LEARNER_DB_PASSWORD", "secret"))


TARGET = parse_dbs_yml()


def psql(args, stdin=None):
    env = dict(os.environ, PGPASSWORD=TARGET["password"])
    return subprocess.run(
        ["psql", "-h", TARGET["host"], "-p", TARGET["port"], "-U", TARGET["user"],
         "-d", TARGET["db"], "-v", "ON_ERROR_STOP=1"] + args,
        input=stdin, capture_output=True, text=True, env=env)


def query(sql):
    res = psql(["-At", "-F", "|", "-c", sql])
    if res.returncode != 0:
        sys.exit("query failed:\n" + res.stderr)
    return [l.split("|") for l in res.stdout.splitlines() if l.strip()]


def run(sql):
    res = psql(["-q", "-c", sql])
    if res.returncode != 0:
        sys.exit("statement failed:\n" + res.stderr)


def read_position():
    text = DBS_YML.read_text(encoding="utf-8")
    m = re.search(r"^catalog_position:\s*(\d+)\s*$", text, re.M)
    return int(m.group(1)) if m else 0


def write_position(pos):
    text = DBS_YML.read_text(encoding="utf-8")
    if re.search(r"^catalog_position:\s*\d+[ \t]*$", text, re.M):
        text = re.sub(r"^catalog_position:\s*\d+[ \t]*$",
                      "catalog_position: %d" % pos, text, flags=re.M)
    else:
        text = text.rstrip("\n") + "\n# Last topic_list_catalog.csv `no` loaded by load_catalog.py.\ncatalog_position: %d\n" % pos
    DBS_YML.write_text(text, encoding="utf-8")


def sql_str(v):
    return "'" + (v or "").replace("'", "''") + "'"


def relocate_base_3000():
    """Free id 1 without destroying the fixture list."""
    rows = query("select id, name from list where id = 1")
    if not rows:
        return
    name = rows[0][1]
    if name.startswith("Essentials 1"):
        return                                     # already the catalog's list 1
    if query("select 1 from list where id = %d" % BASE_3000_NEW_ID):
        run("DELETE FROM list WHERE id = 1")       # a previous run already moved it
        print("  freed id 1 (fixture already at %d)" % BASE_3000_NEW_ID)
        return
    run("""
        INSERT INTO list (id, name, target_lang, user_id, allowed_exercises, description, topic_group)
        SELECT %d, name, target_lang, user_id, allowed_exercises, description, topic_group
          FROM list WHERE id = 1;
        UPDATE list_item SET list_id = %d WHERE list_id = 1;
        DELETE FROM list WHERE id = 1;
    """ % (BASE_3000_NEW_ID, BASE_3000_NEW_ID))
    print("  moved fixture list \"%s\" from id 1 to %d (items repointed, nothing deleted)"
          % (name, BASE_3000_NEW_ID))


def load_words():
    """list_no -> [(position, lexeme_id)], from topic_list_words.csv."""
    by_list = {}
    for r in csv.DictReader(open(WORDS, encoding="utf-8")):
        by_list.setdefault(int(r["list_no"]), []).append(
            (int(r["position"]), int(r["lexeme_id"])))
    for v in by_list.values():
        v.sort()
    return by_list


def load_one(row, words):
    no = int(row["no"])
    items = words.get(no, [])
    if not items:
        return 0, "NO WORDS ASSIGNED - list created empty"

    run("""
        INSERT INTO list (id, name, target_lang, user_id, allowed_exercises, description, topic_group)
        VALUES (%d, %s, '%s', NULL, NULL, %s, %s)
        ON CONFLICT (id) DO UPDATE
           SET name = EXCLUDED.name,
               description = EXCLUDED.description,
               topic_group = EXCLUDED.topic_group;
        DELETE FROM list_item WHERE list_id = %d;
        INSERT INTO list_item (list_id, lexeme_id, position) VALUES %s;
    """ % (no, sql_str(row["name"]), TARGET_LANG, sql_str(row["description"]),
           sql_str(row["group"]), no,
           ",".join("(%d,%d,%d)" % (no, lex, pos) for pos, lex in items)))

    approx = int(row["approx_words"]) if row["approx_words"].strip().isdigit() else None
    note = ""
    if approx is not None and approx != len(items):
        note = "  (catalog approx_words says %d)" % approx
    return len(items), note


def status():
    rows = query("""
        select count(*), coalesce(sum(cnt),0) from (
          select l.id, (select count(*) from list_item li where li.list_id = l.id) cnt
            from list l where l.id between 1 and 204) s
    """)
    print("  catalog lists in DB: %s of 204, holding %s words" % (rows[0][0], rows[0][1]))
    print("  catalog_position: %d" % read_position())
    empty = query("select id, name from list where id between 1 and 204 and not exists (select 1 from list_item li where li.list_id = list.id) order by id")
    if empty:
        print("  lists with NO words: " + ", ".join("%s(%s)" % (i, n[:24]) for i, n in empty))
    fixture = query("select id, name from list where id = %d" % BASE_3000_NEW_ID)
    if fixture:
        print("  fixture list preserved at id %s: %s" % (fixture[0][0], fixture[0][1]))


def main():
    if "--status" in sys.argv:
        status(); return
    if not query("select 1 from information_schema.columns where table_name='list' and column_name='topic_group'"):
        sys.exit("list.topic_group is missing - run the Liquibase changelog first (changeset 010)")
    if "--restart" in sys.argv:
        write_position(0); print("catalog_position reset to 0")

    relocate_base_3000()
    words = load_words()
    catalog = list(csv.DictReader(open(CATALOG, encoding="utf-8")))
    total_words, loaded = 0, 0

    for row in catalog:
        no = int(row["no"])
        if no <= read_position():
            continue
        count, note = load_one(row, words)
        write_position(no)
        total_words += count
        loaded += 1
        print("  [%3d/204] %-46s %3d words%s" % (no, row["name"][:46], count, note))

    print("\nloaded %d lists, %d list_item rows" % (loaded, total_words))
    status()


if __name__ == "__main__":
    main()
