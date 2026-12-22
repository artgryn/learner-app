package com.artgr.learner.service;

import com.artgr.learner.data.entity.Language;
import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.Translation;
import com.artgr.learner.data.entity.TranslationId;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.entity.WordFormId;
import com.artgr.learner.data.entity.CitationForm;
import com.artgr.learner.data.entity.CitationFormId;
import com.artgr.learner.data.entity.ExerciseKind;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.enums.LanguageCode;
import com.artgr.learner.data.presentation.AssemblePayload;
import com.artgr.learner.data.presentation.EnEttPayload;
import com.artgr.learner.data.presentation.MultiSelectPayload;
import com.artgr.learner.data.presentation.OptionsPayload;
import com.artgr.learner.data.presentation.TranslatePayload;
import com.artgr.learner.data.repository.LexemeRepository;
import com.artgr.learner.data.repository.CitationFormRepository;
import com.artgr.learner.data.repository.ExerciseKindRepository;
import com.artgr.learner.data.repository.LexemeEligibilityRepository;
import com.artgr.learner.data.repository.WordFormRepository;
import com.artgr.learner.service.exercise.AssembleBuilder;
import com.artgr.learner.service.exercise.BaseFormBuilder;
import com.artgr.learner.service.exercise.EnEttBuilder;
import com.artgr.learner.service.exercise.ExerciseBuilder;
import com.artgr.learner.service.exercise.ExerciseSupport;
import com.artgr.learner.service.exercise.MultiSelectBuilder;
import com.artgr.learner.service.exercise.ProduceFormBuilder;
import com.artgr.learner.service.exercise.TranslateBuilder;
import com.artgr.learner.service.exercise.WordContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Pure unit tests (no Spring context, no DB) with hand-built fixtures - the
// real seed data only has one lexeme per (lang, pos), so same-pos distractor
// behavior can't be exercised meaningfully against it.
class ExerciseGeneratorTest {

    private static final Language SV = language("sv");
    private static final Language EN = language("en");

    private final LexemeRepository lexemeRepository = mock(LexemeRepository.class);
    private final WordFormRepository wordFormRepository = mock(WordFormRepository.class);
    // Citation conventions now come from the citation_form table rather than a
    // hardcoded map, so the unit test seeds the same nine rows the changeset does.
    private static final List<CitationForm> CITATION_FORMS = List.of(
            citationForm("sv", "noun", "indef_sg"),
            citationForm("sv", "verb", "infinitive"),
            citationForm("sv", "pronoun", "subject"),
            citationForm("sv", "number", "base"),
            citationForm("sv", "adjective", "utrum"),
            citationForm("en", "noun", "sg"),
            citationForm("en", "verb", "infinitive"),
            citationForm("en", "pronoun", "subject"),
            citationForm("en", "adjective", "base"));

    static final List<String> ALL_KINDS = List.of(
            ExerciseKinds.TRANSLATE, ExerciseKinds.ASSEMBLE, ExerciseKinds.EN_ETT,
            ExerciseKinds.BASE_FORM, ExerciseKinds.PRODUCE_FORM, ExerciseKinds.MULTI_SELECT);

    private final CitationFormRepository citationFormRepository = mock(CitationFormRepository.class);
    private final ExerciseKindRepository exerciseKindRepository = mock(ExerciseKindRepository.class);
    // Returns nothing by default, so these unit tests exercise pure CAPABILITY.
    // The curated set is intersected only when present - an uncurated word falls
    // back to what its data supports, which is what the empty stub represents.
    private final LexemeEligibilityRepository lexemeEligibilityRepository =
            mock(LexemeEligibilityRepository.class);
    private final CitationFormResolver citationFormResolver = new CitationFormResolver(citationFormRepository);

    // Adapts the registry-based generator to the call shapes these tests were
    // written against, so the assertions below still read as before-and-after
    // comparable behaviour rather than a rewrite.
    // Stubbed here, not inside Gen: several tests exercise CitationFormResolver
    // directly without building a generator, and the resolver caches on first
    // use - an unstubbed findAll() would cache an empty map for those.
    @BeforeEach
    void stubReferenceData() {
        when(citationFormRepository.findAll()).thenReturn(CITATION_FORMS);
        when(exerciseKindRepository.findRegisteredFor(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(registeredKinds());
    }

    private Gen generator(long seed) {
        return new Gen(seed);
    }

    private final class Gen {

        private final ExerciseGenerator delegate;

        private Gen(long seed) {
            ExerciseSupport support = new ExerciseSupport(
                    lexemeRepository, wordFormRepository, citationFormResolver, new Random(seed));
            List<ExerciseBuilder> builders = List.of(
                    new TranslateBuilder(support),
                    new AssembleBuilder(support),
                    new EnEttBuilder(support),
                    new BaseFormBuilder(support),
                    new ProduceFormBuilder(support),
                    new MultiSelectBuilder(support));
            this.delegate = new ExerciseGenerator(builders, exerciseKindRepository, lexemeEligibilityRepository);
        }

        private Set<String> eligibleTypes(Lexeme lexeme, List<WordForm> forms,
                                          List<Translation> translations, LanguageCode baseLang) {
            return delegate.eligibleKinds(new WordContext(lexeme, forms, translations, LanguageCode.sv, baseLang));
        }

        private List<ExerciseBuilder.GeneratedExercise> buildExerciseQueue(
                Lexeme lexeme, List<WordForm> forms, List<Translation> translations,
                Set<String> allowed, LanguageCode targetLang, LanguageCode baseLang,
                int maxCount, boolean isNew) {
            return delegate.buildExerciseQueue(
                    new WordContext(lexeme, forms, translations, targetLang, baseLang),
                    allowed, List.of(), maxCount, isNew);
        }
    }

    private static List<ExerciseKind> registeredKinds() {
        List<ExerciseKind> kinds = new java.util.ArrayList<>();
        int order = 10;
        for (String code : ALL_KINDS) {
            ExerciseKind kind = new ExerciseKind();
            kind.setCode(code);
            kind.setRenderShape(ExerciseKinds.SHAPE_SINGLE_CHOICE);
            kind.setSortOrder(order);
            order += 10;
            kinds.add(kind);
        }
        return kinds;
    }

    private static CitationForm citationForm(String lang, String pos, String formType) {
        CitationForm cf = new CitationForm();
        cf.setId(new CitationFormId(lang, pos));
        cf.setFormType(formType);
        return cf;
    }

    @Test
    void enEttEligibleOnlyForGenderedNoun() {
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        List<WordForm> husForms = List.of(form(1L, "indef_sg", "hus"));
        Set<String> husEligible = generator(1).eligibleTypes(hus, husForms, List.of(), LanguageCode.en);
        assertTrue(husEligible.contains(ExerciseKinds.EN_ETT));

        Lexeme jag = lexeme(5L, SV, "jag", "pronoun", null, 5);
        List<WordForm> jagForms = List.of(form(5L, "subject", "jag"));
        Set<String> jagEligible = generator(1).eligibleTypes(jag, jagForms, List.of(), LanguageCode.en);
        assertFalse(jagEligible.contains(ExerciseKinds.EN_ETT));
    }

    @Test
    void translateRequiresTranslationLink() {
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        List<WordForm> forms = List.of(form(1L, "indef_sg", "hus"));

        assertFalse(generator(1).eligibleTypes(hus, forms, List.of(), LanguageCode.en).contains(ExerciseKinds.TRANSLATE));

        Lexeme house = lexeme(2L, EN, "house", "noun", null, 500);
        Translation translation = translation(hus, house);
        // translate also needs the PARTNER (house) to have a same-pos
        // sibling to draw distractors from - see translateRequiresSamePosDistractors.
        Lexeme car = lexeme(8L, EN, "car", "noun", null, 250);
        when(lexemeRepository.findDistractorCandidates("en", "noun", 2L, 500)).thenReturn(List.of(car));
        assertTrue(generator(1).eligibleTypes(hus, forms, List.of(translation), LanguageCode.en).contains(ExerciseKinds.TRANSLATE));
    }

    @Test
    void translateRequiresSamePosDistractorsOnTheTranslationPartner() {
        // translate's distractors are drawn from the PARTNER's (base
        // language) same-pos pool, not the lexeme's own - a translation link
        // alone isn't enough if the base-language side has no sibling.
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        List<WordForm> forms = List.of(form(1L, "indef_sg", "hus"));
        Lexeme house = lexeme(2L, EN, "house", "noun", null, 500);
        Translation translation = translation(hus, house);

        when(lexemeRepository.findDistractorCandidates("en", "noun", 2L, 500)).thenReturn(List.of());
        assertFalse(generator(1).eligibleTypes(hus, forms, List.of(translation), LanguageCode.en).contains(ExerciseKinds.TRANSLATE),
                "no same-pos sibling for 'house' in English -> translate must not be offered");
    }

    @Test
    void baseFormRequiresSamePosDistractorsOnTheLexemeItself() {
        // Mirrors multiSelectRequiresTwoFormsAndSamePosDistractors, for
        // base_form's own guard (it draws distractors from the lexeme's OWN
        // same-pos pool, not a translation partner's).
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        List<WordForm> forms = List.of(form(1L, "indef_sg", "hus"), form(1L, "def_sg", "huset"));

        when(lexemeRepository.findDistractorCandidates("sv", "noun", 1L, 600)).thenReturn(List.of());
        assertFalse(generator(1).eligibleTypes(hus, forms, List.of(), LanguageCode.en).contains(ExerciseKinds.BASE_FORM),
                "no same-pos sibling for 'hus' in Swedish -> base_form must not be offered");

        Lexeme bil = lexeme(7L, SV, "bil", "noun", "en", 300);
        when(lexemeRepository.findDistractorCandidates("sv", "noun", 1L, 600)).thenReturn(List.of(bil));
        assertTrue(generator(1).eligibleTypes(hus, forms, List.of(), LanguageCode.en).contains(ExerciseKinds.BASE_FORM));
    }

    @Test
    void wordWithNoEligibleTypeUnderTheListsAllowedExercisesYieldsAnEmptyQueue() {
        // jag: pronoun, no gender - en_ett never eligible for it regardless
        // of data. Restricting a list to en_ett only must skip jag rather
        // than fail (doc/CLAUDE.md - "skip a word that qualifies for nothing").
        Lexeme jag = lexeme(5L, SV, "jag", "pronoun", null, 5);
        List<WordForm> forms = List.of(form(5L, "subject", "jag"), form(5L, "object", "mig"));

        List<ExerciseBuilder.GeneratedExercise> queue = generator(1)
                .buildExerciseQueue(jag, forms, List.of(), Set.of(ExerciseKinds.EN_ETT), LanguageCode.sv, LanguageCode.en, 2, false);

        assertTrue(queue.isEmpty());
    }

    @Test
    void multiSelectRequiresTwoFormsAndSamePosDistractors() {
        Lexeme ga = lexeme(3L, SV, "gå", "verb", null, 80);
        List<WordForm> singleForm = List.of(form(3L, "infinitive", "gå"));
        // Only one form - not enough to multi-select from.
        assertFalse(generator(1).eligibleTypes(ga, singleForm, List.of(), LanguageCode.en).contains(ExerciseKinds.MULTI_SELECT));

        List<WordForm> twoForms = List.of(form(3L, "infinitive", "gå"), form(3L, "present", "går"));
        // Two forms, but no same-pos sibling lexeme exists yet.
        when(lexemeRepository.findDistractorCandidates("sv", "verb", 3L, 80)).thenReturn(List.of());
        assertFalse(generator(1).eligibleTypes(ga, twoForms, List.of(), LanguageCode.en).contains(ExerciseKinds.MULTI_SELECT));

        Lexeme springa = lexeme(7L, SV, "springa", "verb", null, 200);
        when(lexemeRepository.findDistractorCandidates("sv", "verb", 3L, 80)).thenReturn(List.of(springa));
        assertTrue(generator(1).eligibleTypes(ga, twoForms, List.of(), LanguageCode.en).contains(ExerciseKinds.MULTI_SELECT));
    }

    @Test
    void distractorsAreSamePosAndExcludeTheAnswer() {
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        Lexeme house = lexeme(2L, EN, "house", "noun", null, 500);
        Translation translation = translation(hus, house);
        List<WordForm> husForms = List.of(form(1L, "indef_sg", "hus"), form(1L, "def_sg", "huset"));

        Lexeme bil = lexeme(10L, EN, "car", "noun", null, 700);
        Lexeme trad = lexeme(11L, EN, "tree", "noun", null, 720);
        Lexeme verbNotEligible = lexeme(12L, EN, "run", "verb", null, 90); // wrong pos - must never appear
        when(lexemeRepository.findDistractorCandidates("en", "noun", 2L, 500)).thenReturn(List.of(bil, trad));
        when(wordFormRepository.findByLexemeId(2L)).thenReturn(List.of());
        when(wordFormRepository.findByLexemeId(10L)).thenReturn(List.of());
        when(wordFormRepository.findByLexemeId(11L)).thenReturn(List.of());

        ExerciseBuilder.GeneratedExercise exercise = generator(1)
                .buildExerciseQueue(hus, husForms, List.of(translation), Set.of(ExerciseKinds.TRANSLATE), LanguageCode.sv, LanguageCode.en, 1, false)
                .get(0);

        TranslatePayload payload = (TranslatePayload) exercise.exercise();
        assertTrue(payload.options().contains("house"));
        assertFalse(payload.options().contains("run")); // wrong pos never included
        assertTrue(payload.options().size() <= 3); // 1 correct + up to 2 same-pos distractors
    }

    @Test
    void enEttOptionsAlwaysIncludeBothArticlesAndAreShuffled() {
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        List<WordForm> forms = List.of(form(1L, "indef_sg", "hus"));

        ExerciseBuilder.GeneratedExercise ex1 = generator(1)
                .buildExerciseQueue(hus, forms, List.of(), Set.of(ExerciseKinds.EN_ETT), LanguageCode.sv, LanguageCode.en, 1, false)
                .get(0);
        EnEttPayload payload = (EnEttPayload) ex1.exercise();
        assertEquals(Set.of("en", "ett"), Set.copyOf(payload.options()));
        assertEquals("ett", payload.correctAnswer());
        // Prompt must be the bare form, never composed with the article -
        // that would give the answer away.
        assertEquals("hus", ex1.prompt().text());
    }

    @Test
    void sameSeedProducesIdenticalShuffleOrder() {
        Lexeme ga = lexeme(3L, SV, "gå", "verb", null, 80);
        List<WordForm> forms = List.of(
                form(3L, "infinitive", "gå"),
                form(3L, "present", "går"),
                form(3L, "preteritum", "gick"),
                form(3L, "supine", "gått")
        );

        var a = generator(42).buildExerciseQueue(ga, forms, List.of(), Set.of(ExerciseKinds.PRODUCE_FORM), LanguageCode.sv, LanguageCode.en, 1, false).get(0);
        var b = generator(42).buildExerciseQueue(ga, forms, List.of(), Set.of(ExerciseKinds.PRODUCE_FORM), LanguageCode.sv, LanguageCode.en, 1, false).get(0);

        OptionsPayload pa = (OptionsPayload) a.exercise();
        OptionsPayload pb = (OptionsPayload) b.exercise();
        assertEquals(pa.options(), pb.options(), "same seed must produce the same shuffled order");
        assertTrue(pa.options().contains(pa.correctAnswer()));
    }

    @Test
    void assembleLettersIncludeAllAnswerCharactersAndAreShuffled() {
        // "skrev" not "gick": the floor measures the CITATION form, and a verb
        // whose infinitive is 2 letters ("gå") is excluded outright now.
        Lexeme skriva = lexeme(3L, SV, "skriva", "verb", null, 80);
        Lexeme write = lexeme(4L, EN, "write", "verb", null, 40);
        Translation translation = translation(skriva, write);
        List<WordForm> forms = List.of(form(3L, "infinitive", "skriva"));

        ExerciseBuilder.GeneratedExercise ex = generator(1)
                .buildExerciseQueue(skriva, forms, List.of(translation), Set.of(ExerciseKinds.ASSEMBLE), LanguageCode.sv, LanguageCode.en, 1, false)
                .get(0);
        AssemblePayload payload = (AssemblePayload) ex.exercise();

        assertEquals("skriva", payload.correctAnswer());
        assertEquals(6, payload.answerLength());
        assertTrue(payload.letters().size() > 6, "letters must include decoys beyond the answer length");
        // Every character of the answer must be present in the letter pool.
        List<String> lettersCopy = new java.util.ArrayList<>(payload.letters());
        for (char c : payload.correctAnswer().toCharArray()) {
            assertTrue(lettersCopy.remove(String.valueOf(c)), "missing answer letter: " + c);
        }
    }

    @Test
    void curatedEligibilityRemovesAnExerciseThatTheDataWouldOtherwiseSupport() {
        // "och" CAN be assembled - it has a translation and a form - but doing so
        // teaches nothing, so curation drops it. The generator must honour that;
        // otherwise cleaning the table changes what progress counts but not what
        // a session actually serves.
        Lexeme och = lexeme(1L, SV, "och", "conjunction", null, 1);
        Lexeme and = lexeme(2L, EN, "and", "conjunction", null, 1);
        Lexeme but = lexeme(7L, EN, "but", "conjunction", null, 2);
        Translation translation = translation(och, and);
        List<WordForm> forms = List.of(form(1L, "base", "och"));
        when(lexemeRepository.findDistractorCandidates("en", "conjunction", 2L, 1)).thenReturn(List.of(but));

        assertTrue(generator(1).eligibleTypes(och, forms, List.of(translation), LanguageCode.en)
                        .contains(ExerciseKinds.ASSEMBLE),
                "uncurated, the data alone does support assemble");

        when(lexemeEligibilityRepository.findEligible(1L, "en"))
                .thenReturn(List.of(ExerciseKinds.TRANSLATE));
        Set<String> curated = generator(1).eligibleTypes(och, forms, List.of(translation), LanguageCode.en);
        assertFalse(curated.contains(ExerciseKinds.ASSEMBLE), "curation must remove assemble for a grammar word");
        assertTrue(curated.contains(ExerciseKinds.TRANSLATE), "and must leave the word something to practise");
    }

    @Test
    void assembleAlwaysTargetsTheCitationFormForEveryPos() {
        // The assemble prompt is always the LEXEME-level translation (e.g.
        // "I", "go"), which names the CITATION form, not any particular
        // inflection - a non-citation target would show a mismatched clue.
        // Over many draws, only the citation form may ever be the answer -
        // for every pos, not just pronouns (see buildAssemble).
        // 'hennes' not 'jag': assemble now requires >= 4 letters, because
        // building a 2- or 3-letter word from its own letters plus a decoy or
        // two is not an exercise.
        Lexeme hon = lexeme(5L, SV, "hennes", "pronoun", null, 5);
        Lexeme her = lexeme(6L, EN, "her", "pronoun", null, 3);
        Translation translation = translation(hon, her);
        List<WordForm> forms = List.of(
                form(5L, "subject", "hennes"), form(5L, "object", "henne"),
                form(5L, "possessive_c", "hennes"), form(5L, "possessive_n", "hennes"), form(5L, "possessive_pl", "hennes")
        );

        for (long seed = 0; seed < 20; seed++) {
            ExerciseBuilder.GeneratedExercise ex = generator(seed)
                    .buildExerciseQueue(hon, forms, List.of(translation), Set.of(ExerciseKinds.ASSEMBLE), LanguageCode.sv, LanguageCode.en, 1, false)
                    .get(0);
            AssemblePayload payload = (AssemblePayload) ex.exercise();
            assertEquals("hennes", payload.correctAnswer(), "pronoun assemble must always target the citation form");
        }

        // Verbs must ALSO always target the citation form (infinitive) now -
        // no more form variety for assemble, unlike produce_form/multi_select.
        Lexeme skriva = lexeme(3L, SV, "skriva", "verb", null, 80);
        Lexeme write = lexeme(4L, EN, "write", "verb", null, 40);
        Translation skrivaTranslation = translation(skriva, write);
        List<WordForm> skrivaForms = List.of(
                form(3L, "infinitive", "skriva"), form(3L, "present", "skriver"), form(3L, "preteritum", "skrev")
        );
        for (long seed = 0; seed < 20; seed++) {
            ExerciseBuilder.GeneratedExercise ex = generator(seed)
                    .buildExerciseQueue(skriva, skrivaForms, List.of(skrivaTranslation), Set.of(ExerciseKinds.ASSEMBLE), LanguageCode.sv, LanguageCode.en, 1, false)
                    .get(0);
            assertEquals("skriva", ((AssemblePayload) ex.exercise()).correctAnswer(),
                    "verb assemble must always target the citation form (infinitive)");
        }
    }

    @Test
    void produceFormNeverAppearsAnywhereInANewWordsExerciseQueue() {
        // The intro card for a NEW word displays its FULL paradigm -
        // produce_form's distractors ARE those sibling forms, so it must not
        // appear ANYWHERE in this session's queue for the word (not just
        // slot 0 - every produce_form exercise this session would have its
        // whole answer key sitting a few items above it in the same
        // response). It's fine once the word already has history (isNew=false).
        // "skriva", not "gå": assemble needs >= 4 letters now, and without it
        // produce_form would be the word's ONLY eligible kind - at which point
        // the deliberate size()>1 fallback hands it over rather than leaving
        // the word with nothing, and this test would be asserting the fallback
        // instead of the exclusion.
        Lexeme skriva = lexeme(3L, SV, "skriva", "verb", null, 80);
        Lexeme write = lexeme(4L, EN, "write", "verb", null, 40);
        Translation translation = translation(skriva, write);
        List<WordForm> forms = List.of(
                form(3L, "infinitive", "skriva"), form(3L, "present", "skriver"), form(3L, "preteritum", "skrev")
        );
        // assemble and produce_form are both eligible without any distractor
        // stubbing (assemble needs a translation, produce_form needs sibling
        // forms) - two eligible kinds is enough to prove the exclusion.
        Set<String> allTypes = Set.of(ExerciseKinds.ASSEMBLE, ExerciseKinds.PRODUCE_FORM);

        for (long seed = 0; seed < 30; seed++) {
            List<ExerciseBuilder.GeneratedExercise> queue = generator(seed)
                    .buildExerciseQueue(skriva, forms, List.of(translation), allTypes, LanguageCode.sv, LanguageCode.en, 2, true);
            assertTrue(queue.stream().noneMatch(e -> ExerciseKinds.PRODUCE_FORM.equals(e.kind())),
                    "produce_form must not appear anywhere in a new word's queue (seed " + seed + ")");
            assertTrue(queue.stream().anyMatch(e -> ExerciseKinds.ASSEMBLE.equals(e.kind())),
                    "assemble should still be queued as the fallback (seed " + seed + ")");
        }
    }

    @Test
    void produceFormIsAllowedForANewWordWhenItIsTheOnlyEligibleType() {
        // Safety valve: excluding produce_form must never leave a new word
        // with zero exercises - that would mean no /complete result is ever
        // submitted for it, no list_progress row is ever created, and it
        // would stay "new" (and therefore excluded) forever. Better to give
        // its one remaining exercise than none.
        Lexeme ga = lexeme(3L, SV, "gå", "verb", null, 80);
        List<WordForm> forms = List.of(
                form(3L, "infinitive", "gå"), form(3L, "present", "går"), form(3L, "preteritum", "gick")
        );
        // No translation supplied -> assemble/translate ineligible; no
        // distractor stub -> base_form/multi_select ineligible. produce_form
        // (sibling-form-based) is the only type left standing.
        List<ExerciseBuilder.GeneratedExercise> queue = generator(1)
                .buildExerciseQueue(ga, forms, List.of(), Set.of(ExerciseKinds.PRODUCE_FORM), LanguageCode.sv, LanguageCode.en, 1, true);

        assertEquals(1, queue.size());
        assertEquals(ExerciseKinds.PRODUCE_FORM, queue.get(0).kind());
    }

    @Test
    void baseFormAnswerIsTheStoredCitationNotServerComposed() {
        Lexeme hus = lexeme(1L, SV, "hus", "noun", "ett", 600);
        hus.setCitation("ett hus");
        List<WordForm> husForms = List.of(form(1L, "indef_sg", "hus"), form(1L, "def_sg", "huset"));
        Lexeme bil = lexeme(7L, SV, "bil", "noun", "en", 300);
        bil.setCitation("en bil");
        when(lexemeRepository.findDistractorCandidates("sv", "noun", 1L, 600)).thenReturn(List.of(bil));
        when(wordFormRepository.findByLexemeId(7L)).thenReturn(List.of(form(7L, "indef_sg", "bil")));

        ExerciseBuilder.GeneratedExercise ex = generator(1)
                .buildExerciseQueue(hus, husForms, List.of(), Set.of(ExerciseKinds.BASE_FORM), LanguageCode.sv, LanguageCode.en, 1, false)
                .get(0);
        OptionsPayload payload = (OptionsPayload) ex.exercise();
        assertEquals("ett hus", payload.correctAnswer());

        // English verbs are cited "to " + lemma by ingestion (dictionary
        // convention, doc/app-info/Data/word_form.md) - the server just
        // echoes whatever is stored, never composes it.
        Lexeme go = lexeme(4L, EN, "go", "verb", null, 40);
        go.setCitation("to go");
        List<WordForm> goForms = List.of(form(4L, "infinitive", "go"), form(4L, "preteritum", "went"));
        when(wordFormRepository.findByLexemeId(4L)).thenReturn(goForms);
        String composed = citationFormResolver.composedWord(go, goForms);
        assertEquals("to go", composed);
    }

    @Test
    void multiSelectCorrectAnswersAreAllDistinctFormsAndDecoysComeFromSamePosLexeme() {
        Lexeme ga = lexeme(3L, SV, "gå", "verb", null, 80);
        List<WordForm> forms = List.of(
                form(3L, "infinitive", "gå"),
                form(3L, "present", "går"),
                form(3L, "preteritum", "gick")
        );
        Lexeme springa = lexeme(7L, SV, "springa", "verb", null, 200);
        when(lexemeRepository.findDistractorCandidates("sv", "verb", 3L, 80)).thenReturn(List.of(springa));
        when(wordFormRepository.findByLexemeId(7L)).thenReturn(List.of(form(7L, "infinitive", "springa"), form(7L, "present", "springer")));

        ExerciseBuilder.GeneratedExercise ex = generator(1)
                .buildExerciseQueue(ga, forms, List.of(), Set.of(ExerciseKinds.MULTI_SELECT), LanguageCode.sv, LanguageCode.en, 1, false)
                .get(0);
        MultiSelectPayload payload = (MultiSelectPayload) ex.exercise();

        assertEquals(Set.of("gå", "går", "gick"), Set.copyOf(payload.correctAnswers()));
        assertTrue(payload.options().containsAll(payload.correctAnswers()));
        // At least one decoy from the same-pos sibling lexeme must be present.
        assertTrue(payload.options().contains("springa") || payload.options().contains("springer"));
    }

    // --- citation-form convention (CitationFormResolver.hasCitationConvention) ---

    @Test
    void englishNounCitationResolvesToSgNotIndefSg() {
        // en nouns store sg/pl, not the Swedish indef_sg - a pos-only citation
        // map matched neither, making every form "non-citation".
        Lexeme house = lexeme(2L, EN, "house", "noun", null, 500);
        house.setCitation("house");
        List<WordForm> forms = List.of(form(2L, "sg", "house"), form(2L, "pl", "houses"));

        assertTrue(citationFormResolver.isCitationForm(forms.get(0), house), "sg is the English noun citation form");
        assertEquals(List.of("pl"), citationFormResolver.nonCitationForms(house, forms).stream()
                .map(f -> f.getId().getFormType()).toList());
        assertEquals("house", citationFormResolver.citationFormString(house, forms));
    }

    @Test
    void englishNounBaseFormNeverAsksForTheFormItAlreadyShows() {
        Lexeme house = lexeme(2L, EN, "house", "noun", null, 500);
        house.setCitation("house");
        Lexeme car = lexeme(8L, EN, "car", "noun", null, 250);
        car.setCitation("car");
        List<WordForm> forms = List.of(form(2L, "sg", "house"), form(2L, "pl", "houses"));
        when(lexemeRepository.findDistractorCandidates("en", "noun", 2L, 500)).thenReturn(List.of(car));
        when(wordFormRepository.findByLexemeId(2L)).thenReturn(forms);
        when(wordFormRepository.findByLexemeId(8L)).thenReturn(List.of(form(8L, "sg", "car")));

        // The prompt form is drawn at random from the non-citation forms, so
        // one draw could pass by luck. Draw many times from ONE generator -
        // a fresh Random(seed) per iteration would not do: new Random(n)
        // .nextInt(2) returns 1 for every small n, so the "random" pick would
        // be pinned to the same index on every seed and never exercise the
        // citation form at all.
        Gen generator = generator(1);
        Set<String> promptsSeen = new java.util.HashSet<>();
        for (int draw = 0; draw < 40; draw++) {
            ExerciseBuilder.GeneratedExercise exercise = generator.buildExerciseQueue(
                    house, forms, List.of(), Set.of(ExerciseKinds.BASE_FORM),
                    LanguageCode.en, LanguageCode.sv, 1, false).get(0);

            OptionsPayload payload = (OptionsPayload) exercise.exercise();
            promptsSeen.add(exercise.prompt().text());
            assertEquals("house", payload.correctAnswer());
            assertFalse(exercise.prompt().text().equals(payload.correctAnswer()),
                    "exercise must not answer itself (draw " + draw + ")");
        }
        assertEquals(Set.of("houses"), promptsSeen, "only the non-citation form may be prompted");
    }

    @Test
    void posWithoutCitationConventionIsNotEligibleForCitationSingLingExercises() {
        // adverb has no entry in any word_form.md catalog: nothing marks which
        // form is the citation, so base_form/produce_form cannot be built
        // honestly and must not be offered.
        Lexeme snabbt = lexeme(20L, SV, "snabbt", "adverb", null, 400);
        Lexeme ofta = lexeme(21L, SV, "ofta", "adverb", null, 410);
        List<WordForm> forms = List.of(form(20L, "base", "snabbt"), form(20L, "comparative", "snabbare"));
        when(lexemeRepository.findDistractorCandidates("sv", "adverb", 20L, 400)).thenReturn(List.of(ofta));

        Set<String> eligible = generator(1).eligibleTypes(snabbt, forms, List.of(), LanguageCode.en);

        assertFalse(eligible.contains(ExerciseKinds.BASE_FORM), "no citation convention -> no base_form");
        assertFalse(eligible.contains(ExerciseKinds.PRODUCE_FORM), "no citation convention -> no produce_form");
        assertFalse(citationFormResolver.hasCitationConvention(snabbt));
    }

    @Test
    void swedishAdjectiveKeepsItsCitationConvention() {
        // 'adjective' (not 'adj') is the canonical pos spelling - the one the
        // staging word list uses and the one word_form.md's citation table names.
        Lexeme stark = lexeme(30L, SV, "stark", "adjective", null, 700);
        List<WordForm> forms = List.of(
                form(30L, "utrum", "stark"), form(30L, "neutrum", "starkt"), form(30L, "plural", "starka"));

        assertTrue(citationFormResolver.hasCitationConvention(stark));
        assertTrue(citationFormResolver.isCitationForm(forms.get(0), stark), "utrum is the Swedish adjective citation");
        assertEquals(List.of("neutrum", "plural"), citationFormResolver.nonCitationForms(stark, forms).stream()
                .map(f -> f.getId().getFormType()).toList());
    }

    @Test
    void produceFormLabelsEnglishAndAdjectiveFormTypes() {
        // produce_form puts this label in the prompt; a raw code like "pl" or
        // "neutrum" is not a usable instruction to the learner.
        assertEquals("plural", citationFormResolver.formTypeLabel("pl"));
        assertEquals("singular", citationFormResolver.formTypeLabel("sg"));
        assertEquals("3rd-person singular present", citationFormResolver.formTypeLabel("present_3sg"));
        assertEquals("ett-gender (neuter) agreement", citationFormResolver.formTypeLabel("neutrum"));
    }

    private static Language language(String code) {
        Language language = new Language();
        language.setCode(code);
        language.setName(code);
        return language;
    }

    private static Lexeme lexeme(Long id, Language language, String lemma, String pos, String gender, Integer freqRank) {
        Lexeme lexeme = new Lexeme();
        lexeme.setId(id);
        lexeme.setLanguage(language);
        lexeme.setLemma(lemma);
        lexeme.setPos(pos);
        lexeme.setGender(gender);
        lexeme.setFreqRank(freqRank);
        return lexeme;
    }

    private static WordForm form(Long lexemeId, String formType, String value) {
        WordForm wordForm = new WordForm();
        wordForm.setId(new WordFormId(lexemeId, formType));
        wordForm.setForm(value);
        return wordForm;
    }

    private static Translation translation(Lexeme a, Lexeme b) {
        Translation translation = new Translation();
        translation.setId(new TranslationId(a.getId(), b.getId()));
        translation.setLexemeA(a);
        translation.setLexemeB(b);
        return translation;
    }
}
