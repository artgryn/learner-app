package com.artgr.learner.service.exercise;

import com.artgr.learner.data.presentation.ExercisePayload;
import com.artgr.learner.data.presentation.Prompt;

// One exercise kind: whether a word can be asked it, and how to build it.
//
// Adding a kind means adding a @Component implementing this and an
// exercise_kind row - no edit to ExerciseGenerator, no enum change, no client
// release (the client draws from renderShape). That is the whole point of the
// registry; resist adding dispatch that enumerates kinds anywhere else.
//
// supports() is the authority on its own kind's precondition. It must stay in
// step with lexeme_eligibility_v, which answers the same question in SQL for
// progress totals - if they disagree, progress drifts from what sessions
// actually serve.
public interface ExerciseBuilder {

    // Matches exercise_kind.code.
    String kind();

    boolean supports(WordContext ctx);

    // Called only when supports(ctx) is true.
    GeneratedExercise build(WordContext ctx);

    // itemId is deliberately not part of this record - assigned by the caller
    // (SessionService) once it knows the final interleaved position in the
    // session's items array.
    record GeneratedExercise(
            String kind,
            Long lexemeId,
            String formType,
            Prompt prompt,
            ExercisePayload exercise
    ) {
    }
}
