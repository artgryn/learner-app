1. En/Ett word for Swedish [[MVP]]
2. Assemble word from the list of letters — always the word's citation/base form (e.g. "gå", never "gick"), since the prompt (lexeme-level translation) names the citation form [[MVP]]
3. Guess base form of the word by "word-form" [[MVP]]
4. Guess "word-form" of the base word — prompt names the target form (e.g. "flicka (definite singular)"), since the options are sibling forms of the same word and would otherwise all look correct
5. Select correct option in the sentence — NOTE: needs an **example-sentences table** (not yet in [[Data structure]]); the blank points at a specific [[word_form]], distractors = sibling forms. NOT MVP — defer until the table exists.
6. Select correct translation(both directions) [[MVP]]
7. Select correct "word-combo" - en/ett? [[MVP]]
8. Multi-select: select all correct words forms for the base word [[MVP]]

### Generation notes
- Exercises are **server-generated, fully-built** (question + options + answer). Client only renders and reports the result. No exercise logic on the client.
- Which types a word can do is a **data precondition** (e.g. en/ett requires `pos=noun` + `gender` not null; assemble/produce_form require a [[word_form]]).
- A [[list]] may restrict types via `allowed_exercises`. Generated set = list's allowed types ∩ what each word supports.
- Exercise names are **kind codes in the [[exercise_kind]] registry**, not an enum: `en_ett, assemble, translate, base_form, produce_form, multi_select` are what ship today, and the set is **open** — a new target language can register a kind (German der/die/das, a Japanese counter drill) with an `INSERT` plus one `ExerciseBuilder` bean. Nothing may switch exhaustively on the code; clients draw from `renderAs` and discover the set via `GET /exercise-kinds`.
- **Introduce card is NOT an exercise.** It is a separate `itemType` (introduce) in the session `items` array — a no-action teaching card (word + translation + all forms, Next only), never graded/logged, never a registered kind. See [[API]].
