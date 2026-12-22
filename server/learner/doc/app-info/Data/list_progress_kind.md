Per-**(user, list, word, kind)** progress — the grain [[list_progress]] does not have.

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `user_id` | `bigint` NOT NULL | number |
| `list_id` | `bigint` NOT NULL | number |
| `lexeme_id` | `bigint` NOT NULL, FK → lexeme.id | number |
| `kind_code` | `text` NOT NULL, FK → exercise_kind.code | string |
| `correct_count` | `int` NOT NULL DEFAULT 0 | number |
| `wrong_count` | `int` NOT NULL DEFAULT 0 | number |
| `last_is_correct` | `boolean` (nullable) | boolean |
| `sessions_seen` | `int` NOT NULL DEFAULT 0 | number |
| `last_session_id` | `bigint` (nullable) | number |

**Primary key:** (`user_id`, `list_id`, `lexeme_id`, `kind_code`)
**Foreign key:** (`user_id`, `list_id`) → [[user_list]]

**Notes**
- Exists because two things need the kind dimension and aggregate counters cannot answer either: **mastery** ("has this word passed `produce_form`?") and **failure-aware scheduling** ("which kind was failed?").
- A **child table, not a widened [[list_progress]] key**: `wordsMastered` counts rows there, and adding `kind_code` to that primary key would silently multiply the count by the number of kinds per word.
- Same append-log-plus-rollup pattern as the rest of the schema: 1 INSERT into [[attempt]] + 1 UPSERT here per answered exercise. [[attempt]] already records this grain and could answer by aggregation; this keeps reads cheap as it grows.
- `sessions_seen` is stored rather than derived because the **≥3 spaced-session gate** reads it on every progress query. Incremented **once per session**, not per answer — two exercises of the same kind in one sitting are one spaced encounter. `last_session_id` is what makes that idempotent.
- `last_is_correct` supports a future "currently knows" mastery rule. The current rule is monotonic (`correct_count > 0`), which keeps a list reliably completable and is what `EnrollmentService.completeIfMastered` assumes.
