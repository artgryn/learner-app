package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.MultiSelectPayload;
import com.artgr.learner.data.presentation.Prompt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MultiSelectBuilder implements ExerciseBuilder {

    private final ExerciseSupport support;

    public MultiSelectBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.MULTI_SELECT;
    }

    @Override
    public boolean supports(WordContext ctx) {
        return support.distinctFormStrings(ctx.forms()).size() >= 2
                && support.hasSamePosDistractors(ctx.lexeme());
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        List<String> correctAnswers = new ArrayList<>(support.distinctFormStrings(ctx.forms()));
        List<String> decoys = support.samePosDistractorLexemes(ctx.lexeme()).stream()
                .flatMap(other -> support.formsOf(other).stream())
                .map(WordForm::getForm)
                .filter(f -> !correctAnswers.contains(f))
                .distinct()
                .limit(2)
                .toList();
        List<String> options = new ArrayList<>(correctAnswers);
        options.addAll(decoys);
        support.shuffle(options);
        return new GeneratedExercise(kind(), ctx.lexeme().getId(), null,
                new Prompt(support.citations().citationFormString(ctx.lexeme(), ctx.forms()), ctx.targetLang()),
                new MultiSelectPayload(options, correctAnswers));
    }
}
