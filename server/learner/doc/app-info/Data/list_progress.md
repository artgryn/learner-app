Per-word learning progress. **Keyed (user, list, lexeme)** — progress is NOT shared
across lists (a word in two lists is learned twice). Holds the word-level practice
counter (Option A). One row **per (user, list, word)**, created **lazily** on first
practice, **UPSERTed once per attempt**.

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `user_id` | `bigint` NOT NULL | number |
| `list_id` | `bigint` NOT NULL | number |
| `lexeme_id` | `bigint` NOT NULL, FK → lexeme.id | number |
| `times_practiced` | `int` NOT NULL DEFAULT 0 | number |
| `correct` | `int` NOT NULL DEFAULT 0 | number |
| `wrong` | `int` NOT NULL DEFAULT 0 | number |
| `due` | `timestamptz` (nullable) | datetime |
| `mastered_at` | `timestamptz` (nullable) | datetime |
| `mastered_kinds` | `text[]` (nullable) | array of kind codes |

**Primary key:** (`user_id`, `list_id`, `lexeme_id`)
**Foreign key:** (`user_id`, `list_id`) → [[user_list]] (enrollment) — cannot exist without it.

**Notes**
- Write pattern per exercise: **1 INSERT into [[attempt]] + 1 UPSERT here**.
- `times_practiced` counts **word-level** encounters (Option A): incremented whichever
  form was drilled. *Per-form* counts are **derivable from [[attempt]].form_type**,
  not stored here. (Switching to per-form scheduling = Option B = add `form_type`
  to this PK; the attempt log already carries the data to migrate.)
- `mastered_at` NULL = not yet mastered. **Mastery is stamped at session-complete, never recomputed on read** — so a progress query is a null check rather than a per-word applicability lookup, and an answer already given cannot change under a later content update.
- `mastered_kinds` records the applicable kind set **as it stood when mastery was granted**. This is what stops curation from revoking earned progress: filling the 586 withheld verb paradigms raises those words from 2 applicable kinds to 5, which would otherwise un-master 15% of the catalog. Mastery is a historical statement about what the learner demonstrated.
- `times_practiced` is **no longer the mastery signal** — it is a raw counter kept for the `due` heuristic and for reporting. Mastery means "every applicable kind answered correctly across ≥3 distinct sessions", which needs per-kind rows: see [[list_progress_kind]].
- No row = word not started (meaningful; never pre-created at enrollment).
- Per-list % = this table ∩ [[list_item]]. Overall goal = `COUNT(DISTINCT lexeme_id)`.
