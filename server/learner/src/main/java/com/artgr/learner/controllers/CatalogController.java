package com.artgr.learner.controllers;

import com.artgr.learner.data.entity.WordList;
import com.artgr.learner.data.enums.LanguageCode;
import com.artgr.learner.data.presentation.LanguagePair;
import com.artgr.learner.data.presentation.LanguageResponse;
import com.artgr.learner.data.presentation.ExerciseKindResponse;
import com.artgr.learner.data.presentation.ListDetail;
import com.artgr.learner.data.presentation.ListSummary;
import com.artgr.learner.data.presentation.ListWord;
import com.artgr.learner.data.repository.ExerciseKindRepository;
import com.artgr.learner.service.CatalogService;
import com.artgr.learner.service.ProgressService;
import com.artgr.learner.service.LanguagePairService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CatalogController {

    private final CatalogService catalogService;
    private final LanguagePairService languagePairService;
    private final ProgressService progressService;
    private final ExerciseKindRepository exerciseKindRepository;

    public CatalogController(CatalogService catalogService, LanguagePairService languagePairService,
                             ProgressService progressService,
                             ExerciseKindRepository exerciseKindRepository) {
        this.catalogService = catalogService;
        this.languagePairService = languagePairService;
        this.progressService = progressService;
        this.exerciseKindRepository = exerciseKindRepository;
    }

    // Secured counterpart to GET /public/init's languagePairs - see
    // doc/api/swagger.yaml for why the same data is exposed both ways.
    @GetMapping("/language-pairs")
    public ResponseEntity<List<LanguagePair>> languagePairs() {
        return ResponseEntity.ok(languagePairService.all());
    }

    @GetMapping("/languages")
    public ResponseEntity<List<LanguageResponse>> languages() {
        List<LanguageResponse> body = catalogService.languages().stream()
                .map(language -> new LanguageResponse(LanguageCode.valueOf(language.getCode()), language.getName()))
                .toList();
        return ResponseEntity.ok(body);
    }

    @GetMapping("/lists")
    public ResponseEntity<List<ListSummary>> lists(
            @RequestParam LanguageCode target,
            @RequestParam LanguageCode base
    ) {
        List<ListSummary> body = catalogService.listsFor(target, base).stream()
                .map(this::toSummary)
                .toList();
        return ResponseEntity.ok(body);
    }

    // Discovery for the open exercise vocabulary. A client reads renderAs to
    // draw a kind it has never heard of; without this endpoint the registry
    // would still need a client release per kind.
    @GetMapping("/exercise-kinds")
    public ResponseEntity<List<ExerciseKindResponse>> exerciseKinds() {
        List<ExerciseKindResponse> body = exerciseKindRepository.findAllByOrderBySortOrderAsc().stream()
                .map(k -> new ExerciseKindResponse(
                        k.getCode(), k.getRenderShape(), k.getRequiresFeature(), k.isNeedsPartner()))
                .toList();
        return ResponseEntity.ok(body);
    }

    @GetMapping("/lists/{listId}")
    public ResponseEntity<ListDetail> listDetail(
            @PathVariable Long listId,
            // Required because the achievable kind set depends on the language
            // PAIR: translate and assemble need a translation partner in the
            // learner's base language, so the same list practises different
            // kinds for different base languages.
            @RequestParam LanguageCode base
    ) {
        WordList list = catalogService.requireList(listId);
        // The ACHIEVABLE set, not list.allowed_exercises. The latter is
        // editorial intent and defaulted to all six when null, so it told
        // clients that a numbers list practises gender choice - four kinds no
        // word in it can support.
        return ResponseEntity.ok(new ListDetail(
                list.getId(),
                list.getName(),
                list.getTopicGroup(),
                list.getDescription(),
                LanguageCode.valueOf(list.getTargetLang().getCode()),
                catalogService.wordCount(list.getId()),
                progressService.practisedExercises(listId, base.name())
        ));
    }

    // Catalog data only - no per-user mastery; cross-reference
    // GET /enrollments/{listId}/progress (keyed by lexemeId) for that.
    @GetMapping("/lists/{listId}/items")
    public ResponseEntity<List<ListWord>> listWords(
            @PathVariable Long listId,
            @RequestParam LanguageCode base
    ) {
        return ResponseEntity.ok(catalogService.wordsFor(listId, base));
    }

    private ListSummary toSummary(WordList list) {
        return new ListSummary(
                list.getId(),
                list.getName(),
                list.getTopicGroup(),
                list.getDescription(),
                LanguageCode.valueOf(list.getTargetLang().getCode()),
                catalogService.wordCount(list.getId())
        );
    }
}
