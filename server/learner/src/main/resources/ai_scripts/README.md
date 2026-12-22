# ai_scripts — words_db -> learner_db ingestion

Moves curated vocabulary from the **staging** database (`words_db`, one flat
`word` table) into the **application** database (`learner_db`), in chunks of 30,
resuming from `current_position` in `../dbs.yml`.

Per staging row it writes:

| target | what |
| ------ | ---- |
| `lexeme` (sv) | id = staging id = `freq_rank`, so ids stay traceable to `swedish_base_3000.txt` rank |
| `lexeme` (en) | POS-aligned partner, id auto-assigned, deduplicated on `(lang, lemma, pos)` |
| `translation` | one undirected pair (`lexeme_a < lexeme_b`) |
| `word_form` | paradigms on **both** sides — English is a full target language |
| `list_item` | membership of list 1 "Swedish base 3000", `position` = frequency rank |

## Two scripts, one cursor

Both `run_chunks.py` and `analyze_eligibility.py` resume from `current_position`
in `../dbs.yml`. Both are idempotent (one `ON CONFLICT DO NOTHING`, the other
`DO UPDATE`), so sharing it cannot corrupt data — but **do not interleave them**,
or each will skip work the other has "already passed". Run one to completion,
then `--restart` the other.

`analyze_eligibility.py` must run **after** ingestion finishes, never alongside
it: applicability depends on the same-pos distractor pool as well as the word, so
a language analysed mid-ingestion records early words as ineligible for
`translate`, `base_form` and `multi_select` and never revisits them.

## Running

```sh
python3 run_chunks.py          # ingests every remaining chunk, then stops
```

No dependencies beyond `python3` and `psql`. Connection details are read from
`../dbs.yml`. Safe to re-run: every statement is `ON CONFLICT DO NOTHING`, and
rewinding `current_position` and re-running changes no row counts.

To re-ingest from scratch, empty the content tables and set
`current_position: 0`.

### Credentials

`db.seed` (words_db) works as written. **`db.application` does not** — the role
`seeduser_learner` has `rolconnlimit = 0` so it can never connect, and
`seeduser` holds no privileges on `learner_db`. The script therefore writes as
`myuser`/`secret` (what `application.yml` and `compose.yaml` use). Override with
`LEARNER_DB_USER` / `LEARNER_DB_PASSWORD` once a working role exists.

## Files

| file | purpose |
| ---- | ------- |
| `run_chunks.py` | the chunk loop: read position, build SQL, commit, advance position |
| `analyze_eligibility.py` | curates `lexeme_exercise_eligibility`: reads each word's data capability from `lexeme_eligibility_v`, drops exercises that make no sense for that word, writes the result. 50 per chunk, same `current_position` cursor. `--status` reports coverage, `--restart` rewinds to 0 |
| `morph_sv.py` | Swedish inflection — curated irregulars first, rules second |
| `morph_en.py` | English inflection — irregular tables plus regular `-s/-ed/-ing` rules |
| `chunk1.py` | ranks 1–30, hand-authored (see below); emits `chunk1.sql` |
| `review_needed.csv` | every word whose paradigm was withheld, with the reason |

## What is deliberately NOT generated

Swedish inflection class is **not recoverable from spelling**: `bil -> bilar`
but `sak -> saker`; `tala -> talar` but `köpa -> köper`. `words_db` carries no
class information, so guessing would have fabricated paradigms for 997 of 3001
words (33%) — and `word_form` is exactly what `produce_form`, `base_form` and
`multi_select` quiz.

So only vouched-for forms are stored:

- **554 consonant-final en-nouns** — `indef_sg`/`def_sg` are certain either way
  and are stored; the plural is withheld.
- **443 verbs** — only the infinitive is certain; the rest is withheld.
- `infl_class` is **NULL** for exactly these 997, meaning "not yet classified"
  rather than a wrong class. Everything else carries a real class.

Those words are still fully learnable — `translate` and `assemble` need only the
citation form and a translation. The app's own `eligibleTypes` declines the
form-drilling exercise types for them, with no special-casing.

**To upgrade a withheld word:** add it to the relevant table in `morph_sv.py`
(`NOUN_ER`, `NOUN_IRREGULAR`, `STRONG`, `WEAK2`, `WEAK3`), rewind
`current_position` to just below its rank, and re-run — the new forms attach to
the existing lexeme.

## Ranks 1–30 were hand-authored

`chunk1.py` holds ranks 1–30 (the highest-frequency function words) as
hand-written data, including pronoun paradigms `run_chunks.py` would not
derive. Re-ingesting those ranks through `run_chunks.py` would produce thinner
data, so run `chunk1.py` for that range instead.

## Known issue in the generated data

`det`, `den` and `sig` have an `object` form spelled identically to their
citation form. Pronouns *do* have a citation convention, so
`CitationFormResolver.hasCitationConvention` does not exclude them, and
`base_form`/`produce_form` can draw that form — putting the answer in the
prompt. The data is correct Swedish; the fix belongs in `ExerciseGenerator`
(filter non-citation forms to those spelled differently from the citation form).
