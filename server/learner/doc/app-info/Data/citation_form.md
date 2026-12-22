Which `form_type` is the citation (headword) form, per (language, pos). **Reference data.**

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `lang` | `char(2)` NOT NULL, FK → language.code | string |
| `pos` | `text` NOT NULL | string |
| `form_type` | `text` NOT NULL | string |

**Primary key:** (`lang`, `pos`)

**Notes**
- Replaced a hardcoded nine-entry map in `CitationFormResolver`, so adding a language is a row rather than a code change.
- **No row = no citation convention, and that is the rule, not missing data.** `base_form` and `produce_form` are only offered when a convention exists: without one, every form counts as non-citation and the prompt can display the very answer it asks for. Uninflected parts of speech (adverb, preposition, conjunction, interjection) legitimately have no row.
- Keyed by language as well as pos because the inventories genuinely differ: a Swedish noun cites `indef_sg` but an English noun cites `sg`; a Swedish adjective cites `utrum`, an English one `base`. A pos-only key resolved English form_types to nothing, making the citation form askable as a target. See [[word_form]].
