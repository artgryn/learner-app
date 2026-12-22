Which target languages offer which exercise kinds. **Reference data.**

| Attribute | SQL Type | General Type |
|-----------|----------|--------------|
| `target_lang` | `char(2)` NOT NULL, FK → language.code | string |
| `kind_code` | `text` NOT NULL, FK → exercise_kind.code | string |

**Primary key:** (`target_lang`, `kind_code`)

**Notes**
- A junction rather than a column on [[exercise_kind]] because one kind (gender choice) legitimately serves several languages and not others — a single nullable `target_lang` column could not express that.
- **The top of the containment chain:**
  `language_exercise_kind(target)` ⊇ union over a list's words of `applicable(word)` ⊇ `applicable(word) ∩ list.allowed_exercises`.
  The middle term is a **union**, not a subset of any one word — a list can practise gender choice for its nouns while several of its own words cannot.
- Swedish is registered for all six. English has no rows: it is a base language today, never a target, and `en_ett` could not apply to it anyway (0 of 2,791 English lexemes carry a gender).
