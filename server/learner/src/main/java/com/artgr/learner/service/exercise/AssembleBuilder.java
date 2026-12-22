package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.presentation.AssemblePayload;
import com.artgr.learner.data.presentation.Prompt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AssembleBuilder implements ExerciseBuilder {

    // Swedish-only for now (the only MVP target language) - decoy letters for
    // assemble. Ties into the LanguageCode business-logic seam; extend
    // per-language when a second target language is added.
    private static final String SWEDISH_ALPHABET = "abcdefghijklmnopqrstuvwxyzåäö";


    private final ExerciseSupport support;

    public AssembleBuilder(ExerciseSupport support) {
        this.support = support;
    }

    @Override
    public String kind() {
        return ExerciseKinds.ASSEMBLE;
    }

    // Needs a translation, since its prompt cue IS the base-language
    // translation - there is no fallback.
    //
    // DATA CAPABILITY ONLY. Whether assembling a given word is WORTH asking is
    // a judgement about that word - spelling "ko" teaches something, spelling
    // "och" does not - and it lives in the curated lexeme_exercise_eligibility
    // table, not as a length rule here. A length rule got it exactly backwards:
    // it excluded short content nouns (ko, by, ed, fe) and kept long function
    // words (inte, till, från).
    @Override
    public boolean supports(WordContext ctx) {
        return !ctx.forms().isEmpty() && support.partnerOf(ctx).isPresent();
    }

    @Override
    public GeneratedExercise build(WordContext ctx) {
        // The prompt is always the LEXEME-level translation (e.g. "go"), which
        // names the CITATION form, not any particular inflection - a
        // non-citation target (e.g. "gick") would show a mismatched clue (this
        // used to be pronoun-only, since case forms translate to genuinely
        // different English words like I/my/me, but the same mismatch applies
        // to every pos, just less jarringly). Assemble always targets the
        // citation/base form; other kinds (produce_form, multi_select) still
        // provide form variety.
        List<WordForm> pool = ctx.forms().stream()
                .filter(f -> support.citations().isCitationForm(f, ctx.lexeme()))
                .toList();
        if (pool.isEmpty()) {
            pool = ctx.forms();
        }
        WordForm target = pool.get(support.random().nextInt(pool.size()));
        Lexeme partner = support.partnerOf(ctx).orElseThrow();
        Prompt prompt = new Prompt(partner.getLemma(), ctx.baseLang());

        String answer = target.getForm();
        List<String> letters = new ArrayList<>();
        answer.chars().forEach(c -> letters.add(String.valueOf((char) c)));
        int decoyCount = Math.max(1, (int) Math.round(answer.length() * 0.5));
        for (int i = 0; i < decoyCount; i++) {
            letters.add(String.valueOf(
                    SWEDISH_ALPHABET.charAt(support.random().nextInt(SWEDISH_ALPHABET.length()))));
        }
        support.shuffle(letters);

        return new GeneratedExercise(kind(), ctx.lexeme().getId(), target.getId().getFormType(),
                prompt, new AssemblePayload(letters, answer.length(), answer));
    }
}
