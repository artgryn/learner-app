package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.Translation;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.repository.LexemeRepository;
import com.artgr.learner.data.repository.WordFormRepository;
import com.artgr.learner.service.CitationFormResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

// Distractor selection, translation-partner lookup and shuffling - the
// machinery every builder shares. Extracted so the builders hold only their
// own rules and the distractor conventions stay defined once.
@Component
public class ExerciseSupport {

    private final LexemeRepository lexemeRepository;
    private final WordFormRepository wordFormRepository;
    private final CitationFormResolver citationFormResolver;
    private final Random random;

    public ExerciseSupport(
            LexemeRepository lexemeRepository,
            WordFormRepository wordFormRepository,
            CitationFormResolver citationFormResolver,
            Random random
    ) {
        this.lexemeRepository = lexemeRepository;
        this.wordFormRepository = wordFormRepository;
        this.citationFormResolver = citationFormResolver;
        this.random = random;
    }

    public CitationFormResolver citations() {
        return citationFormResolver;
    }

    public Random random() {
        return random;
    }

    public <T> void shuffle(List<T> items) {
        Collections.shuffle(items, random);
    }

    public WordForm pickRandom(List<WordForm> forms) {
        return forms.get(random.nextInt(forms.size()));
    }

    public Set<String> distinctFormStrings(List<WordForm> forms) {
        return forms.stream().map(WordForm::getForm).collect(Collectors.toSet());
    }

    public List<Lexeme> samePosDistractorLexemes(Lexeme lexeme) {
        int freqRank = lexeme.getFreqRank() == null ? 0 : lexeme.getFreqRank();
        return lexemeRepository.findDistractorCandidates(
                lexeme.getLanguage().getCode(), lexeme.getPos(), lexeme.getId(), freqRank);
    }

    // Guards the choice exercises that draw decoys from other lexemes. A word
    // without same-pos siblings is not eligible for them, rather than degrading
    // to a one-option "choice" - matching LexemeRepository.findDistractorCandidates'
    // deliberate lack of an any-pos fallback.
    public boolean hasSamePosDistractors(Lexeme lexeme) {
        return !samePosDistractorLexemes(lexeme).isEmpty();
    }

    public String composedCitation(Lexeme lexeme) {
        return citationFormResolver.composedWord(lexeme, wordFormRepository.findByLexemeId(lexeme.getId()));
    }

    public List<WordForm> formsOf(Lexeme lexeme) {
        return wordFormRepository.findByLexemeId(lexeme.getId());
    }

    // Each distractor's OWN citation form, composed with its own article if
    // applicable - otherwise only the correct answer would carry an article,
    // giving the answer away.
    public List<String> buildDistractorCitations(Lexeme answerLexeme, int desiredCount) {
        String answerCitation = composedCitation(answerLexeme);
        return samePosDistractorLexemes(answerLexeme).stream()
                .map(this::composedCitation)
                .filter(c -> !c.equals(answerCitation))
                .distinct()
                .limit(desiredCount)
                .toList();
    }

    public Optional<Lexeme> findTranslationPartner(Long lexemeId, List<Translation> translations, String desiredLangCode) {
        for (Translation t : translations) {
            Lexeme other = t.getLexemeA().getId().equals(lexemeId) ? t.getLexemeB() : t.getLexemeA();
            if (other.getLanguage().getCode().equals(desiredLangCode)) {
                return Optional.of(other);
            }
        }
        return Optional.empty();
    }

    public Optional<Lexeme> partnerOf(WordContext ctx) {
        return findTranslationPartner(ctx.lexeme().getId(), ctx.translations(), ctx.baseLang().name());
    }

    public List<String> mutableList(List<String> source) {
        return new ArrayList<>(source);
    }
}
