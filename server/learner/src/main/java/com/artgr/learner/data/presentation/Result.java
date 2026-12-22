package com.artgr.learner.data.presentation;

// itemId references an ExerciseItem's itemId - IntroduceItem is never
// submitted here (nothing to grade). exerciseType is an open kind code,
// validated against the registry on submit rather than by an enum.
public record Result(String itemId, Long lexemeId, String exerciseType, String formType,
                     boolean isCorrect, Integer elapsedMs) {
}
