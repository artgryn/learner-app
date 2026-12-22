# API changes: the exercise + mastery model

**Audience:** an engineer or AI agent building against this API, or updating a client
that was written before these changes.
**Status:** implemented and verified against the running server. Every JSON payload
below is a real response captured from the API, not an illustration.
**Scope:** `doc/api/swagger.yaml` is the normative contract; this file explains the
*reasoning*, the *migration*, and the *behaviour you should expect*, which a schema
cannot carry.

---

## 1. The one idea behind every change

The old model had a single closed list of six exercise types, and a single global
constant that defined mastery for every word. Both were wrong for the same reason:
**they treated a property of the data as a property of the configuration.**

Three things were tangled into `exerciseType` and have been separated:

| layer | question it answers | where it now lives |
| ----- | ------------------- | ------------------ |
| **Render shape** | how does a client *draw* this? | `renderAs` on every exercise item |
| **Exercise kind** | what skill is being tested? | `exerciseType` — now an **open** vocabulary |
| **Applicability** | can/should *this word* be asked it? | server-side, per word |

The practical consequence for a client: **draw from `renderAs`, label from
`exerciseType`, and never assume you know the full set of kinds.**

### Why open the vocabulary

The app is built to take more target languages. Swedish gender choice (`en_ett`) is
one instance of "pick the grammatical marker"; German `der/die/das` and Spanish
`el/la` are the same exercise with a different option set. A Japanese counter drill
is a different exercise entirely. With a closed enum, each of those needed a database
type change, a server redeploy and a coordinated client release. Kinds are now rows
in a server-side registry: adding one is an `INSERT` plus one server-side builder.

`renderAs` is what makes that safe for clients. There are only **three** shapes, and
there is no plan to add more — a kind invented next year still renders as one of
them, so a client written today keeps working without modification.

---

## 2. Breaking changes

Four. In the order they will bite.

### 2.1 `exerciseType` is no longer an enum — stop switching exhaustively on it

**Before:** `exerciseType` was one of exactly six values. Clients built a component
per value and could safely `switch` with no default branch.

**After:** it is an open string. The six below are what ships today; more will come
without an API version bump.

```
translate · en_ett · assemble · base_form · produce_form · multi_select
```

**What a client must do:**

- Switch on **`renderAs`**, which has exactly three values, to choose the input widget.
- Use `exerciseType` only to pick an instruction label.
- For an unrecognised `exerciseType`, **render it anyway** using `renderAs` and fall
  back to a generic instruction ("Choose the correct answer"). Never throw, never skip
  the item, never fail the session.
- Fetch `GET /exercise-kinds` to learn the current vocabulary (see §4).

**Why this is phrased as a rule rather than a suggestion:** a client that refuses
unknown codes turns a purely additive server change into a client-side outage. The
server has no way to detect or warn about that.

### 2.2 `GET /lists/{listId}` now requires `?base=`

```
GET /v1/lists/62              -> 400
GET /v1/lists/62?base=en      -> 200
```

**Why:** the response includes which exercises the list actually practises, and two of
the six kinds (`translate`, `assemble`) need a translation partner in the learner's
base language. The same list therefore practises a different set for an
English-speaking learner than for a German-speaking one. The server cannot answer
without knowing who is asking.

### 2.3 `ListDetail.allowedExercises` → `practisedExercises`

Renamed **and** re-meant. The old field was the curator's permitted set and defaulted
to all six when unset — so it told clients that a list of numbers practises gender
choice and noun inflection, four kinds no word in it can support.

`practisedExercises` is what the list **will actually generate**: the union over its
words of (what the word supports ∩ what the language offers ∩ what the curator
permits). Never null; an empty array would mean the list cannot generate anything,
which is a content fault worth surfacing rather than hiding.

### 2.4 `exercisesNeeded` keeps its type and changes its meaning

Was `totalWords × 9`. Is now **the sum, over the list's words, of how many exercise
kinds each word can be asked**.

A progress bar computing `exercisesCompleted / exercisesNeeded` keeps working
untouched — the denominator simply becomes true. The old one overstated the catalog
by ~93%, so bars under-reported by roughly half on grammar-heavy lists.

```jsonc
// GET /v1/enrollments — "Food 1: Fruit and berries", 11 words
{
  "listId": 62, "name": "Food 1: Fruit and berries",
  "baseLang": "en", "targetLang": "sv", "status": "active",
  "wordsMastered": 0, "totalWords": 11,
  "exercisesCompleted": 0,
  "exercisesNeeded": 66,            // was 99 (11 × 9). 66 = the real sum
  "sessions": { "done": 0, "estimatedTotal": 4 },
  "lastActiveAt": "2026-12-22T15:41:49.413035Z"
}
```

**Do not divide `exercisesNeeded` by `totalWords` to recover a per-word target.** Word
targets differ — see §5.

---

## 3. The exercise contract, with a real example of every kind

Six kinds collapse onto three render shapes. These are verbatim API responses.

### `single_choice` — pick one of `options`, compare to `correctAnswer`

Covers `translate`, `en_ett`, `base_form`, `produce_form`, and any future
single-answer kind.

```jsonc
// translate — prompt in the target language, options in the base language
{
  "itemId": "it_02", "itemType": "exercise",
  "exerciseType": "translate", "renderAs": "single_choice",
  "lexemeId": 26, "formType": null,
  "prompt": { "text": "år", "lang": "sv" },
  "exercise": {
    "optionsLang": "en",                               // only translate sends this
    "options": ["time", "human being", "year", "day"],
    "correctAnswer": "year"
  }
}

// en_ett — the gender marker. Always exactly two options for Swedish.
{
  "itemId": "it_28", "itemType": "exercise",
  "exerciseType": "en_ett", "renderAs": "single_choice",
  "lexemeId": 26, "formType": null,
  "prompt": { "text": "år", "lang": "sv" },            // bare form, no article
  "exercise": { "options": ["ett", "en"], "correctAnswer": "ett" }
}

// base_form — given an inflected form, pick the dictionary form (with its article)
{
  "itemId": "it_01", "itemType": "exercise",
  "exerciseType": "base_form", "renderAs": "single_choice",
  "lexemeId": 26, "formType": "indef_pl",
  "prompt": { "text": "år", "lang": "sv" },
  "exercise": {
    "options": ["en dag", "ett år", "en tid", "en människa"],
    "correctAnswer": "ett år"
  }
}

// produce_form — given the dictionary form, pick the named inflection.
// NOTE the prompt text names which form is wanted; render it as given.
{
  "itemId": "it_28", "itemType": "exercise",
  "exerciseType": "produce_form", "renderAs": "single_choice",
  "lexemeId": 26, "formType": "indef_pl",
  "prompt": { "text": "år (indefinite plural)", "lang": "sv" },
  "exercise": { "options": ["år", "året", "åren"], "correctAnswer": "år" }
}
```

Note `translate` carries `optionsLang` and the others do not. Treat it as optional and
default to the prompt's language when absent.

### `multi_choice` — toggle several, compare the set to `correctAnswers`

```jsonc
{
  "itemId": "it_46", "itemType": "exercise",
  "exerciseType": "multi_select", "renderAs": "multi_choice",
  "lexemeId": 26, "formType": null,
  "prompt": { "text": "år", "lang": "sv" },
  "exercise": {
    "options": ["åren", "året", "dagen", "dag", "år"],
    "correctAnswers": ["året", "år", "åren"]           // plural key, unordered
  }
}
```

Compare as a **set**, not a list — order is not meaningful. Requires a confirm action;
there is no single-tap answer.

### `assemble` — build the answer from `letters`

```jsonc
{
  "itemId": "it_19", "itemType": "exercise",
  "exerciseType": "assemble", "renderAs": "assemble",
  "lexemeId": 26, "formType": "indef_sg",
  "prompt": { "text": "year", "lang": "en" },          // prompt is the TRANSLATION
  "exercise": {
    "letters": ["r", "v", "å"],                        // includes decoys
    "answerLength": 2,                                 // answer is 2 of the 3
    "correctAnswer": "år"
  }
}
```

`letters` always contains decoys beyond the answer, so `letters.length > answerLength`.
Use `answerLength` to size the answer slots. Note the prompt is in the **base**
language here while every other kind prompts in the target language — `prompt.lang`
tells you which, so read it rather than assuming.

### The introduce card is not an exercise

```jsonc
{
  "itemId": "it_01", "itemType": "introduce",
  "lexemeId": 26,
  "card": {
    "word": "ett år", "lemma": "år", "pos": "noun", "gender": "ett",
    "translation": "year",
    "forms": [
      { "formType": "indef_sg", "form": "år" },
      { "formType": "def_sg",   "form": "året" },
      { "formType": "indef_pl", "form": "år" },
      { "formType": "def_pl",   "form": "åren" }
    ]
  }
}
```

It has **no `exerciseType` and no `renderAs`** — branch on `itemType` first. It is
never graded and must never appear in a results payload. A word's first session always
opens with its card.

---

## 4. Additive changes — safe to adopt whenever

### `GET /v1/exercise-kinds`

```jsonc
[
  { "code": "translate",    "renderAs": "single_choice", "requiresFeature": null,     "needsPartner": true  },
  { "code": "assemble",     "renderAs": "assemble",      "requiresFeature": null,     "needsPartner": true  },
  { "code": "en_ett",       "renderAs": "single_choice", "requiresFeature": "gender", "needsPartner": false },
  { "code": "base_form",    "renderAs": "single_choice", "requiresFeature": null,     "needsPartner": false },
  { "code": "produce_form", "renderAs": "single_choice", "requiresFeature": null,     "needsPartner": false },
  { "code": "multi_select", "renderAs": "multi_choice",  "requiresFeature": null,     "needsPartner": false }
]
```

Cache per session. Use it to pre-build labels and to assert the client handles every
`renderAs` in use. `requiresFeature` and `needsPartner` are informational — the server
has already applied them by the time an item reaches you.

### `ListSummary` gained `topicGroup` and `description`

```jsonc
// GET /v1/lists?target=sv&base=en  — 204 lists across 27 groups
{
  "listId": 62, "name": "Food 1: Fruit and berries",
  "topicGroup": "Food & drink",
  "description": "apple, pear, banana, orange, lemon, grape, strawberry, blueberry, lingonberry.",
  "targetLang": "sv", "totalWords": 11
}
```

Group the catalog by `topicGroup` rather than parsing names. Both fields are authored
content and may be null on non-catalog lists.

---

## 5. Mastery: what it means now, and what the user experiences

### The definition

> A word is **mastered** when every exercise kind applicable to it has been answered
> **correctly** at least once, across **three or more distinct sessions**.

Three clauses, each load-bearing:

- **"every applicable kind"** — the target comes from the word, not from config. A
  gendered noun like `bil` has six; a conjunction like `och` has one.
- **"correctly"** — previously mastery counted attempts and ignored outcomes, so a
  word answered wrong nine times out of nine was "mastered".
- **"three distinct sessions"** — a separate gate, not an emergent effect. Without it,
  a word with one applicable kind would be mastered by a single correct answer in one
  sitting, and the spaced-practice guarantee would collapse.

### Mastery is stamped, never recomputed

Once granted it is permanent, and the server records *what was required at the time*.
This matters because the word data is still improving: filling in missing verb
paradigms widens what those words support. Without the snapshot, a learner who
finished a list would find it unfinished after a content update. **A client can treat
mastery as monotonic** — it never goes backwards.

### What this looks like to a user

Practising a list with everything answered correctly:

| session | what happens |
| ------- | ------------ |
| 1 | new words introduced, each with its card, then its first exercises. Nothing is mastered yet — the 3-session gate forbids it. |
| 2 | those words return for different exercise kinds; more new words introduced. |
| 3 | the first words reach their third session and **become mastered together**. |
| 4+ | later batches finish the same way; the list completes when every word is mastered. |

So **nothing is mastered before session 3, and then words master in batches.** A
progress bar driven by `wordsMastered` sits at zero for two sessions and then jumps.
If that reads badly, drive the bar from `exercisesCompleted / exercisesNeeded`
instead, which advances with every kind newly passed.

### Answering wrong

A wrong answer does not reset anything. It does two things: the kind is **not** marked
covered, and that kind is served **first** next time the word appears. Failed kinds
come before never-attempted ones, which come before already-passed ones. A user who
keeps missing `produce_form` for one word will keep seeing exactly that, rather than
random drilling.

### Expected session shape

A derived session is an **ordered** `items` array and must be presented in order. A
word's exercises are never adjacent — the server interleaves — so do not regroup by
word.

```
POST /v1/enrollments/62/sessions
  -> 36 items: 9 introduce cards + 27 exercises
     kinds: translate ×9, assemble ×9, en_ett ×9
```

`produce_form` never appears in a word's **first** session: the introduce card above
it displays the full paradigm, which is that exercise's answer key.

Session length varies substantially by list, from roughly 2 to 13 minutes, because a
word costs one to three exercises depending on how many kinds apply. A grammar list of
function words is genuinely short; a noun list is long. **Do not hard-code a session
length or an item count.**

---

## 6. What is *not* available yet

- **Per-word mastery is not exposed.** `WordProgress` returns
  `(lexemeId, timesPracticed, correct, wrong, due)`. `timesPracticed` is no longer the
  mastery signal, so a "learned" tick on the list-details screen cannot be computed
  correctly from the current payload. Needs an additive `mastered` field; ask before
  building that screen.
- **`due` is written but not used for scheduling.** The scheduler is deliberately not
  time-gated — an in-progress word is always eligible. Do not show "next review in …".
- **`POST /sessions/{id}/answers`** (mid-session sync) is still stubbed `501`. Buffer
  results locally and send them once at `/complete`.

---

## 7. Quick reference

| change | kind | client action |
| ------ | ---- | ------------- |
| `exerciseType` open vocabulary | **breaking** | switch on `renderAs`; tolerate unknown codes |
| `renderAs` added | **required to read** | three values; choose the input widget |
| `GET /lists/{id}` needs `?base=` | **breaking** | add the parameter or get 400 |
| `allowedExercises` → `practisedExercises` | **breaking** | rename; it now means *will generate* |
| `exercisesNeeded` re-meant | **semantic** | keep using it as a denominator; don't derive per-word |
| `GET /exercise-kinds` | additive | cache per session |
| `topicGroup`, `description` | additive | group and describe catalog cards |
| mastery = all kinds correct × 3 sessions | **behavioural** | expect zero mastered until session 3 |
| per-word `mastered` flag | **missing** | do not infer from `timesPracticed` |

**Normative contract:** `doc/api/swagger.yaml`, verified field-for-field against the
running server. Where this document and the schema disagree, the schema is right and
this file is stale — report it.
