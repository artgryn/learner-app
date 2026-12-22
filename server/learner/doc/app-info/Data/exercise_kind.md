The registry of exercise kinds. **Reference data** — written by changesets, never by the app.

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `code` | `text` PK | string |
| `render_shape` | `text` NOT NULL, CHECK in (single_choice, multi_choice, assemble) | string |
| `requires_feature` | `text` (nullable) | string |
| `needs_partner` | `boolean` NOT NULL DEFAULT false | boolean |
| `sort_order` | `int` NOT NULL DEFAULT 100 | number |

**Notes**
- **Replaced the `exercise_type` enum** (changeset 003). An enum closed the vocabulary: every new language-specific kind needed an `ALTER TYPE` plus a lockstep redeploy of the Java enum, which made adding a language a schema migration. Adding a kind is now an `INSERT` plus one `ExerciseBuilder` bean.
- `render_shape` is the load-bearing column. It is what lets a client **draw a kind it was never built against** — the six current kinds collapse onto three shapes, and `OptionsPayload` / `EnEttPayload` / `TranslatePayload` are already the same wire shape. It is published as `renderAs` on every exercise item and via `GET /exercise-kinds`. Without it an open vocabulary is useless to clients.
- `requires_feature` gates on a grammatical property (`gender`) so one kind can serve every language that has it, rather than being re-registered per language. **Currently declarative only** — scoping resolves from [[language_exercise_kind]], because there is no language-feature table yet.
- `needs_partner` marks kinds that depend on the language **pair** rather than the target alone: `translate` and `assemble` need a translation partner in the learner's base language, which no per-target row can express.
- `en_ett` keeps its Swedish-specific code deliberately. The general concept is "choose the gender marker" (der/die/das, el/la); renaming is a separate breaking change to swagger and the client.
