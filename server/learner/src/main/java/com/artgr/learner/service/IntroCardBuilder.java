package com.artgr.learner.service;

import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.Translation;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.LanguageCode;
import com.artgr.learner.data.presentation.IntroduceItem;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Assembles the intro card from lexeme + word_form + translation - no new
// storage, nothing logged on view (doc/app-info/API.md "Introduce card").
@Component
public class IntroCardBuilder {

    // Paradigm display order, keyed (lang, pos) because the form_type
    // inventories are per-language (doc/app-info/Data/word_form.md catalogs)
    // - a pos-only key left every English paradigm, whose types are sg/pl and
    // present_3sg rather than the Swedish ones, falling through to "unknown".
    // Unknown form_types (or a (lang, pos) not in the catalogs) still sort
    // after known ones, in whatever order the DB returned them.
    private static final Map<String, List<String>> PARADIGM_ORDER = Map.ofEntries(
            Map.entry("sv:noun", List.of("indef_sg", "def_sg", "indef_pl", "def_pl")),
            Map.entry("sv:verb", List.of("infinitive", "present", "preteritum", "supine", "imperative", "present_participle", "past_participle")),
            Map.entry("sv:pronoun", List.of("subject", "object", "possessive_c", "possessive_n", "possessive_pl")),
            Map.entry("sv:adjective", List.of("utrum", "neutrum", "plural", "definite", "comparative", "superlative")),
            Map.entry("sv:number", List.of("base")),
            Map.entry("en:noun", List.of("sg", "pl")),
            Map.entry("en:verb", List.of("infinitive", "present_3sg", "preteritum", "supine", "present_participle")),
            Map.entry("en:pronoun", List.of("subject", "object")),
            Map.entry("en:adjective", List.of("base", "comparative", "superlative"))
    );

    private final CitationFormResolver citationFormResolver;

    public IntroCardBuilder(CitationFormResolver citationFormResolver) {
        this.citationFormResolver = citationFormResolver;
    }

    public IntroduceItem.Card build(Lexeme lexeme, List<WordForm> forms, List<Translation> translations, LanguageCode baseLang) {
        String word = citationFormResolver.composedWord(lexeme, forms);
        String translation = resolveTranslation(lexeme, translations, baseLang);
        List<IntroduceItem.FormEntry> formEntries = forms.stream()
                .sorted(Comparator.comparingInt(f -> paradigmIndex(lexeme, f.getId().getFormType())))
                .map(f -> new IntroduceItem.FormEntry(f.getId().getFormType(), f.getForm()))
                .toList();
        return new IntroduceItem.Card(word, lexeme.getLemma(), lexeme.getPos(), lexeme.getGender(), translation, formEntries);
    }

    // note carries translation nuance (doc/CLAUDE.md - e.g. "to go, to
    // walk"), a richer signal than the partner's citation; fall back to the
    // partner's stored citation (not the bare lemma) when the word has no
    // note, so the base-language side reads consistently with the target-
    // language citation (doc/app-info/Data/word_form.md - "to go", not "go").
    private String resolveTranslation(Lexeme lexeme, List<Translation> translations, LanguageCode baseLang) {
        if (lexeme.getNote() != null && !lexeme.getNote().isBlank()) {
            return lexeme.getNote();
        }
        return findTranslationPartner(lexeme.getId(), translations, baseLang.name())
                .map(partner -> partner.getCitation() != null ? partner.getCitation() : partner.getLemma())
                .orElse(null);
    }

    private int paradigmIndex(Lexeme lexeme, String formType) {
        List<String> order = PARADIGM_ORDER.get(lexeme.getLanguage().getCode() + ":" + lexeme.getPos());
        int index = order == null ? -1 : order.indexOf(formType);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    private Optional<Lexeme> findTranslationPartner(Long lexemeId, List<Translation> translations, String desiredLangCode) {
        for (Translation t : translations) {
            Lexeme other = t.getLexemeA().getId().equals(lexemeId) ? t.getLexemeB() : t.getLexemeA();
            if (other.getLanguage().getCode().equals(desiredLangCode)) {
                return Optional.of(other);
            }
        }
        return Optional.empty();
    }
}
