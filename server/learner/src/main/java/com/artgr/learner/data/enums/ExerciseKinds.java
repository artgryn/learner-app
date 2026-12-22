package com.artgr.learner.data.enums;

// Kind codes for the exercises that ship today. DELIBERATELY NOT AN ENUM: the
// exercise vocabulary is open, registered in the `exercise_kind` table, so a
// new language can add a kind with an INSERT plus one ExerciseBuilder bean
// rather than an ALTER TYPE and a redeploy. An enum here would close the set
// again and reintroduce exactly that coupling.
//
// These constants exist so the built-in builders can refer to their own kind
// without a string literal; nothing should switch exhaustively over them, and
// code must never assume this list is complete. Ask the registry
// (ExerciseKindRepository) for what exists, not this class.
//
// Values match exercise_kind.code, the JSON wire format, and the form_type
// labels in doc/api/swagger.yaml exactly, so no name mapping is needed.
public final class ExerciseKinds {

    public static final String TRANSLATE = "translate";
    public static final String ASSEMBLE = "assemble";
    // Swedish-specific code kept on purpose. The general concept is "choose the
    // gender marker" (der/die/das, el/la), which exercise_kind.requires_feature
    // = 'gender' already expresses; renaming the code is a separate breaking
    // change to swagger and the client, not a prerequisite for the registry.
    public static final String EN_ETT = "en_ett";
    public static final String BASE_FORM = "base_form";
    public static final String PRODUCE_FORM = "produce_form";
    public static final String MULTI_SELECT = "multi_select";

    // Render shapes - what a client needs in order to draw an exercise it has
    // never heard of. Mirrors exercise_kind.render_shape's CHECK constraint.
    public static final String SHAPE_SINGLE_CHOICE = "single_choice";
    public static final String SHAPE_MULTI_CHOICE = "multi_choice";
    public static final String SHAPE_ASSEMBLE = "assemble";

    private ExerciseKinds() {
    }
}
