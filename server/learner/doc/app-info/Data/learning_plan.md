**No table for MVP — placeholder.**

The "learning plan" (how a [[list]] splits into [[sessions]]) is **computed on demand**,
not stored:
- Next session = query over [[list_progress]] (`due` words) + new words from the
  enrolled [[list]] not yet started, sliced to a 6–10 min budget.
- Total sessions = `ceil(list_size / new-words-per-session) + 2` (estimate: introduce
  every word, then drain the tail; 2 = the ≥3-spaced-sessions floor minus the session
  that introduced the word). A floor — a word with more applicable kinds than
  `exercises-per-word-per-session` needs extra sessions to cover them all.
- Spacing/scheduling logic (FSRS or simpler) decides *when* a word resurfaces.

Revisit only if scheduling becomes expensive enough to cache. Do not precompute upcoming sessions.
