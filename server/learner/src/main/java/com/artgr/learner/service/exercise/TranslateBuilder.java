package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.Prompt;
import com.artgr.learner.data.presentation.TranslatePayload;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TranslateBuilder implements ExerciseBuilder {

    private final ExerciseSupport support;

    public TranslateBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.TRANSLATE;
    }

    // Distractors are the PARTNER'S (base-language) same-pos pool, so the guard
    // is on the partner having same-pos siblings - a word without enough of them
    // is not eligible for a choice exercise that needs them, rather than
    // degrading to a one-option "choice".
    @Override
    public boolean supports(WordContext ctx) {
        return support.partnerOf(ctx).filter(support::hasSamePosDistractors).isPresent();
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        Lexeme partner = support.partnerOf(ctx).orElseThrow();
        List<String> options = support.mutableList(support.buildDistractorCitations(partner, 3));
        String correctAnswer = support.composedCitation(partner);
        options.add(correctAnswer);
        support.shuffle(options);
        return new GeneratedExercise(kind(), ctx.lexeme().getId(), null,
                new Prompt(support.citations().citationFormString(ctx.lexeme(), ctx.forms()), ctx.targetLang()),
                new TranslatePayload(ctx.baseLang(), options, correctAnswer));
    }
}
