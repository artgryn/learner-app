package com.artgr.learner.data.presentation;

// One entry of GET /exercise-kinds.
//
// renderAs is why this endpoint exists: it lets a client discover how to draw
// kinds it was not built against, so the server can register a new kind without
// a coordinated client release. Clients must treat `code` as an open vocabulary
// and must not switch exhaustively on it.
public record ExerciseKindResponse(
        String code,
        String renderAs,
        // Grammatical property the target language must have, e.g. "gender".
        // null = none.
        String requiresFeature,
        // true = needs a translation partner in the learner's base language, so
        // availability depends on the language pair, not the target alone.
        boolean needsPartner
) {
}
