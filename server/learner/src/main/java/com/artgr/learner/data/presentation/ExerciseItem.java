package com.artgr.learner.data.presentation;

public record ExerciseItem(
        String itemId,
        String itemType,
        String exerciseType,
        // How to DRAW this exercise: single_choice | multi_choice | assemble.
        // Sent so a client can render a kind it has never heard of - without it
        // an open exercise vocabulary is useless to clients, because every new
        // kind would still need a coordinated client release.
        String renderAs,
        Long lexemeId,
        String formType,
        Prompt prompt,
        ExercisePayload exercise
) implements SessionItem {

    public ExerciseItem(String itemId, String exerciseType, String renderAs, Long lexemeId,
                        String formType, Prompt prompt, ExercisePayload exercise) {
        this(itemId, "exercise", exerciseType, renderAs, lexemeId, formType, prompt, exercise);
    }
}
