**Purpose:** fetch the session and drive the ordered `items[]` — this is the controller view, not a screen the user "sees" as itself.  this view will have multiple sub-views depending on the `itemType`. At the end navigates to the [[greetings]]

**Components:** progress bar (item i of N)[[shared-components]], a slot that renders the current item by `itemType`, exit(interrupt the session, session should be restarted), no bottom navigation menu.  

**Sub-views:**
- intro card - (itemType: introduce). first exposure — teach the word before testing it. Word, translation and all word forms. used to remmeber the word.
- Exercise cards - [[exercise]]

**Data:** `POST /enrollments/{listId}/sessions` → `{ sessionId, items[] }`. Holds items + a local results buffer in device storage.  

**Navigation:** [[home]], [[greetings]]

**States:**

- `loading` (deriving session),
- `active` (rendering current item),
- `empty` (nothing due + no new words → "You're caught up" → Home),
- `error`.  
    **Logic:** walks `items` in order; on each, switches to view 8 or 9; buffers results locally; **no network per item**.

##### API
`POST /enrollments/{listId}/sessions` → `{ sessionId, items[] }`.



## intro card
Intro card (itemType: introduce)

**Purpose:** first exposure — teach the word before testing it.  
**Components:**

- composed `word` (e.g. "ett hus" — article included),
- `translation`,
- **forms table** (the paradigm — `forms[]`, client localizes the `formType` labels),
- **Next** button only (no answer, no grading).  
    **Data:** rendered entirely from the item's `card` (already in the session response — no call).  
    **States:** `shown` → Next advances. No loading/error (data's in hand). Writes nothing.

##### API
No API — rendered from the item's `card` already in the session response.


## Exercise (itemType: exercise) — polymorphic by **renderAs**

**Purpose:** one graded task.  
**Components (shared shell):** prompt area (`prompt.text`), instruction label (client-localized from `exerciseType`), answer area (varies), feedback flash (correct/wrong, shown after local grading), auto-advance or Next.  

**Switch on `renderAs`, NOT on `exerciseType`.** `exerciseType` is an open
vocabulary — kinds live in a server-side registry, so a new target language can
add one (German der/die/das, a Japanese counter drill) without a client release.
A client that switches exhaustively on `exerciseType` breaks the first time that
happens; one that switches on `renderAs` renders the new kind correctly on day
one. Use `exerciseType` only for the instruction label, and fall back to a
generic label for a code you don't recognize — never refuse to render.

**Answer-area variants — three, not six:**

- `single_choice` — option buttons from `options`, answer is `correctAnswer`.
  Covers `translate` (options in `optionsLang`), `en_ett` (two buttons, en/ett),
  `base_form` and `produce_form`, and any future single-answer kind.
- `multi_choice` — multi-toggle options + confirm, answer is `correctAnswers`.
  Covers `multi_select`.
- `assemble` — letter tiles (`letters`, positional) + answer slots
  (`answerLength`).

`GET /exercise-kinds` lists every registered kind with its `renderAs`, so a
client can cache labels and verify it handles each shape.  
    **Data:** rendered from the item's `exercise` payload; **graded locally** against `correctAnswer`/`correctAnswers`; result appended to the local buffer.  
    **States:** `presented · answered(correct|wrong, flash) · advancing`. No network.

##### API
No API — rendered from the item's `exercise` payload; graded locally.  
(Optional, deferred) `POST /sessions/{sessionId}/answers` for mid-session sync — **not MVP** (stubbed 501).