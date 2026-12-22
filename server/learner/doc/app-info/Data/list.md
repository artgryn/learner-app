| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `id` | `bigint` PK (identity) | number |
| `name` | `text` NOT NULL | string |
| `target_lang` | `char(2)` NOT NULL, FK → language.code | string |
| `user_id` | `bigint` (nullable) | number |
| `allowed_exercises` | `text[]` (nullable) | array of kind codes |

**Notes**
- `user_id` NULL = curated/global list; set = user- or AI-generated list (post-MVP feature, column reserved now).
- `allowed_exercises` NULL = every kind registered for the target language; a set = only those. Enables themed lists (en/ett-only, verbs-only). See [[Exercises]].
- **It is EDITORIAL INTENT, not capability.** It says what a curator permits, not whether any word in the list can support it. Setting it to a kind no word supports yields a list that generates nothing — validate on write. The catalog API deliberately publishes the *achievable* set (`practisedExercises`) instead, computed as the union over the list's words.
- No longer the `exercise_type` enum: that type was dropped (changeset 003) because it closed the vocabulary — every new language-specific kind would have needed an `ALTER TYPE` plus a lockstep redeploy. Kind codes are now `text` registered in `exercise_kind`. No FK here, since Postgres cannot reference from an array element; validate in the service layer.
- **Three gates decide what a word is asked**, not one: `language_exercise_kind` (does this language offer the kind), the word's data (can the exercise be built), and `lexeme_exercise_eligibility` (is it worth asking). This column intersects with all three. At generation time a word qualifying for nothing is skipped, never fatal.
