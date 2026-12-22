package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.OptionsPayload;
import com.artgr.learner.data.presentation.Prompt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ProduceFormBuilder implements ExerciseBuilder {

    private final ExerciseSupport support;

    public ProduceFormBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.PRODUCE_FORM;
    }

    // Needs a citation convention for the same reason as base_form. Its own
    // extra guard is "enough distinct forms to offer a real distractor", not
    // same-pos siblings, because its distractors are sibling forms of THIS
    // word rather than other lexemes.
    @Override
    public boolean supports(WordContext ctx) {
        return support.citations().hasCitationConvention(ctx.lexeme())
                && !support.citations().nonCitationForms(ctx.lexeme(), ctx.forms()).isEmpty()
                && support.distinctFormStrings(ctx.forms()).size() >= 2;
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        WordForm target = support.pickRandom(
                support.citations().nonCitationForms(ctx.lexeme(), ctx.forms()));
        // Distractors are sibling forms of the SAME word (not other lexemes) -
        // testing confusion within one paradigm, per the produce_form example
        // in doc/api/swagger.yaml.
        List<String> options = ctx.forms().stream()
                .map(WordForm::getForm)
                .filter(f -> !f.equals(target.getForm()))
                .distinct()
                .limit(3)
                .collect(Collectors.toCollection(ArrayList::new));
        options.add(target.getForm());
        support.shuffle(options);
        // The bare citation form alone ("flicka") doesn't say which sibling form
        // is wanted - every option is a grammatically valid inflection of it, so
        // without naming the target (e.g. "definite singular") more than one
        // option reads as defensibly correct.
        String promptText = support.citations().citationFormString(ctx.lexeme(), ctx.forms())
                + " (" + support.citations().formTypeLabel(target.getId().getFormType()) + ")";
        return new GeneratedExercise(kind(), ctx.lexeme().getId(), target.getId().getFormType(),
                new Prompt(promptText, ctx.targetLang()),
                new OptionsPayload(options, target.getForm()));
    }
}
