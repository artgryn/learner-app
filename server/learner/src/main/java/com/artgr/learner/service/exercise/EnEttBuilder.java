package com.artgr.learner.service.exercise;

import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.EnEttPayload;
import com.artgr.learner.data.presentation.Prompt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// Gender choice. Scoped to Swedish by its language_exercise_kind registration
// and by exercise_kind.requires_feature = 'gender'; a German or Spanish
// equivalent is the same single_choice shape with a different option set, which
// is why the option list belongs in data rather than here when that day comes.
@Component
public class EnEttBuilder implements ExerciseBuilder {

    private final ExerciseSupport support;

    public EnEttBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.EN_ETT;
    }

    @Override
    public boolean supports(WordContext ctx) {
        return "noun".equals(ctx.lexeme().getPos()) && ctx.lexeme().getGender() != null;
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        List<String> options = new ArrayList<>(List.of("en", "ett"));
        support.shuffle(options);
        // Bare citation form only - composing the article here would give away
        // the answer to the exercise that is testing the article itself.
        return new GeneratedExercise(kind(), ctx.lexeme().getId(), null,
                new Prompt(support.citations().citationFormString(ctx.lexeme(), ctx.forms()), ctx.targetLang()),
                new EnEttPayload(options, ctx.lexeme().getGender()));
    }
}
