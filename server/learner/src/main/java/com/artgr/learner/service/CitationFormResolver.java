package com.artgr.learner.service;

import com.artgr.learner.data.entity.CitationForm;
import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.repository.CitationFormRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// Shared by ExerciseGenerator (base_form answers, en_ett/translate/
// produce_form/multi_select prompts) and IntroCardBuilder (card.word) - both
// need the identical citation-form-by-pos convention and Swedish
// article/att composition (doc/CLAUDE.md "Swedish specifics").
@Component
public class CitationFormResolver {

    private final CitationFormRepository citationFormRepository;

    public CitationFormResolver(CitationFormRepository citationFormRepository) {
        this.citationFormRepository = citationFormRepository;
    }

    // (lang, pos) -> the citation form_type, loaded from the `citation_form`
    // table rather than hardcoded, so adding a language is a row. Keyed by
    // language as well as pos because the inventories genuinely differ: a
    // Swedish noun cites indef_sg but an English noun cites sg, a Swedish
    // adjective cites utrum but an English one base. A pos-only key resolved
    // those English form_types to nothing, so isCitationForm() was false for
    // the word's ENTIRE paradigm and the citation form could be handed to
    // base_form/produce_form as the form to ask for.
    //
    // Cached on first use: reference data, written only by changesets, and
    // read on every exercise built.
    private volatile Map<String, String> citationFormTypes;

    // "full name" column of doc/app-info/Data/word_form.md's catalogs - the same
    // labels ingestion/docs already use for these codes. produce_form needs this: its prompt
    // is a bare citation form (e.g. "flicka") with several sibling forms as options (flickan,
    // flickor, flickorna) - without naming which inflection is being asked for, every sibling
    // option reads as an equally defensible answer, not just the intended one.
    private static final Map<String, String> FORM_TYPE_LABELS = Map.ofEntries(
            Map.entry("indef_sg", "indefinite singular"),
            Map.entry("def_sg", "definite singular"),
            Map.entry("indef_pl", "indefinite plural"),
            Map.entry("def_pl", "definite plural"),
            Map.entry("infinitive", "infinitive"),
            Map.entry("present", "present"),
            Map.entry("preteritum", "past"),
            Map.entry("supine", "supine"),
            Map.entry("imperative", "imperative"),
            Map.entry("present_participle", "present participle"),
            Map.entry("past_participle", "past participle"),
            Map.entry("subject", "subject form"),
            Map.entry("object", "object form"),
            Map.entry("possessive_c", "possessive (en-gender)"),
            Map.entry("possessive_n", "possessive (ett-gender)"),
            Map.entry("possessive_pl", "possessive plural"),
            Map.entry("base", "base form"),
            // English catalog (word_form.md "form_type catalog - English")
            Map.entry("sg", "singular"),
            Map.entry("pl", "plural"),
            Map.entry("present_3sg", "3rd-person singular present"),
            // Adjective catalog (word_form.md "Swedish adjectives", plus the
            // English base/comparative/superlative set)
            Map.entry("utrum", "en-gender (common) agreement"),
            Map.entry("neutrum", "ett-gender (neuter) agreement"),
            Map.entry("plural", "plural agreement"),
            Map.entry("definite", "definite agreement"),
            Map.entry("comparative", "comparative"),
            Map.entry("superlative", "superlative")
    );

    private String citationFormType(Lexeme lexeme) {
        return citationFormTypes().get(lexeme.getLanguage().getCode() + ":" + lexeme.getPos());
    }

    private Map<String, String> citationFormTypes() {
        Map<String, String> cached = citationFormTypes;
        if (cached == null) {
            cached = citationFormRepository.findAll().stream().collect(Collectors.toMap(
                    cf -> cf.getId().getLang().trim() + ":" + cf.getId().getPos(),
                    CitationForm::getFormType));
            citationFormTypes = cached;
        }
        return cached;
    }

    // Whether this (lang, pos) has a citation-form convention at all. The
    // exercise types that must tell the citation form apart from the rest of
    // the paradigm (base_form, produce_form) are not offered when it does
    // not: with no convention every form counts as non-citation, so the
    // citation form itself can be picked as the form to ask for while the
    // prompt already displays it. Uninflected parts of speech (adverb,
    // preposition, conjunction, interjection) have no catalog entry in
    // doc/app-info/Data/word_form.md and land here.
    public boolean hasCitationConvention(Lexeme lexeme) {
        return citationFormType(lexeme) != null;
    }

    // Falls back to the raw code (underscores as spaces) for a form_type not yet in the
    // catalog above, rather than throwing - form_type is open text (doc/CLAUDE.md), so new
    // codes can appear before this catalog is updated for them.
    public String formTypeLabel(String formType) {
        return FORM_TYPE_LABELS.getOrDefault(formType, formType.replace('_', ' '));
    }

    // Bare citation form (no article/marker) - used wherever showing the
    // article would give away an answer (e.g. en_ett's own prompt).
    public String citationFormString(Lexeme lexeme, List<WordForm> forms) {
        String citationType = citationFormType(lexeme);
        if (citationType != null) {
            Optional<String> form = forms.stream()
                    .filter(f -> f.getId().getFormType().equals(citationType))
                    .map(WordForm::getForm)
                    .findFirst();
            if (form.isPresent()) {
                return form.get();
            }
        }
        return lexeme.getLemma();
    }

    // The ready-to-display headword ("ett hus", "att gå", "to go"). STORED by
    // ingestion, per language (doc/app-info/Data/lexeme.md) - the server is
    // language-agnostic and composes nothing here. Falls back to the bare
    // citation form only for legacy/defective data that predates the stored
    // column.
    public String composedWord(Lexeme lexeme, List<WordForm> forms) {
        String citation = lexeme.getCitation();
        return citation != null ? citation : citationFormString(lexeme, forms);
    }

    public boolean isCitationForm(WordForm form, Lexeme lexeme) {
        String citationType = citationFormType(lexeme);
        return citationType != null && citationType.equals(form.getId().getFormType());
    }

    public List<WordForm> nonCitationForms(Lexeme lexeme, List<WordForm> forms) {
        return forms.stream().filter(f -> !isCitationForm(f, lexeme)).toList();
    }
}
