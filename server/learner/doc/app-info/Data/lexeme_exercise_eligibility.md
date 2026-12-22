Which exercise kinds each word **should actually be asked**. Curated, one row per (word, base language).

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `lexeme_id` | `bigint` NOT NULL, FK → lexeme.id | number |
| `base_lang` | `char(2)` NOT NULL, FK → language.code | string |
| `eligible` | `text[]` NOT NULL | array of kind codes |
| `computed_at` | `timestamptz` NOT NULL DEFAULT now() | datetime |

**Primary key:** (`lexeme_id`, `base_lang`)

**Notes**
- `base_lang` is **the LEARNER'S known language, not the word's**. The word's own language is `lexeme.lang` and is already implied by `lexeme_id`. Keyed this way because `translate` and `assemble` need a translation partner in the learner's base language, so one Swedish word yields a different kind set for an English learner than for a German one. Storing the *target* language here instead would collapse those rows into one and carry no information.
- **Capability vs judgement.** The `lexeme_eligibility_v` view answers "what does this word's DATA support". This table answers "what is worth asking". They differ: assembling `ko` (cow) or `by` (village) from their letters practises spelling; assembling `och`, `jag` or `din` practises nothing, because the word is grammatical machinery rather than vocabulary. The axis is **word class, not length** — a length rule gets it backwards, excluding two-letter content nouns while keeping four-letter function words.
- Written by `ai_scripts/analyze_eligibility.py`, in chunks of 50, resuming from `current_position` in `dbs.yml`. Curation only ever **subtracts** from capability; it can never add.
- **Read with a fallback.** A word with no row falls back to the view, so newly ingested words (or a new language) stay teachable before curation runs — over-offering is recoverable, silently dropping a word class is not.
- Recompute the whole table **at the end** of an ingestion run, never per row: applicability depends on the same-pos distractor pool as well as the word, so a language ingested from zero would record early words as ineligible and never revisit them. A full rebuild measures ~49 ms for 3,001 words.
