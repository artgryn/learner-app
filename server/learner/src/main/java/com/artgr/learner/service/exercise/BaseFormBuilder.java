package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.OptionsPayload;
import com.artgr.learner.data.presentation.Prompt;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BaseFormBuilder implements ExerciseBuilder {

    private final ExerciseSupport support;

    public BaseFormBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.BASE_FORM;
    }

    // base_form and produce_form both single out the citation form - one asks
    // for it, the other excludes it from what it asks for - so both need the
    // word's (lang, pos) to HAVE a citation convention. Without one,
    // nonCitationForms() returns the whole paradigm and the citation form
    // becomes an askable target while the prompt already shows it.
    //
    // Distractors here are the lexeme's OWN same-pos pool, hence that guard too.
    @Override
    public boolean supports(WordContext ctx) {
        return support.citations().hasCitationConvention(ctx.lexeme())
                && !support.citations().nonCitationForms(ctx.lexeme(), ctx.forms()).isEmpty()
                && support.hasSamePosDistractors(ctx.lexeme());
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        WordForm target = support.pickRandom(
                support.citations().nonCitationForms(ctx.lexeme(), ctx.forms()));
        String correctAnswer = support.citations().composedWord(ctx.lexeme(), ctx.forms());
        List<String> options = support.mutableList(support.buildDistractorCitations(ctx.lexeme(), 3));
        options.add(correctAnswer);
        support.shuffle(options);
        return new GeneratedExercise(kind(), ctx.lexeme().getId(), target.getId().getFormType(),
                new Prompt(target.getForm(), ctx.targetLang()),
                new OptionsPayload(options, correctAnswer));
    }
}
