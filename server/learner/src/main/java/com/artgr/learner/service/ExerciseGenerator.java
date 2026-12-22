package com.artgr.learner.service;

import com.artgr.learner.data.entity.ExerciseKind;
import com.artgr.learner.data.entity.ListProgressKind;
import com.artgr.learner.data.enums.ExerciseKinds;
import com.artgr.learner.data.repository.ExerciseKindRepository;
import com.artgr.learner.data.repository.LexemeEligibilityRepository;
import com.artgr.learner.service.exercise.ExerciseBuilder;
import com.artgr.learner.service.exercise.WordContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// Resolves which exercise kinds a word can be asked and builds its queue for a
// session. Word SELECTION lives in SessionScheduler; card building in
// IntroCardBuilder; the per-kind rules in the ExerciseBuilder beans.
//
// This class deliberately contains no knowledge of individual kinds. Dispatch
// is by registry lookup, so adding a kind touches an exercise_kind row and one
// new @Component and nothing here.
@Component
public class ExerciseGenerator {

    private final Map<String, ExerciseBuilder> buildersByKind;
    private final ExerciseKindRepository exerciseKindRepository;
    private final LexemeEligibilityRepository lexemeEligibilityRepository;

    public ExerciseGenerator(List<ExerciseBuilder> builders,
                             ExerciseKindRepository exerciseKindRepository,
                             LexemeEligibilityRepository lexemeEligibilityRepository) {
        this.buildersByKind = builders.stream()
                .collect(Collectors.toMap(ExerciseBuilder::kind, Function.identity(),
                        (a, b) -> { throw new IllegalStateException("Two builders claim kind " + a.kind()); },
                        LinkedHashMap::new));
        this.exerciseKindRepository = exerciseKindRepository;
        this.lexemeEligibilityRepository = lexemeEligibilityRepository;
    }

    // The middle term of the containment chain: kinds registered for the target
    // language, that this word's data supports, AND that are worth asking for
    // this particular word.
    //
    // Three gates, each answering a different question:
    //   registry   - does this language offer the kind at all?
    //   builder    - can this word's data produce the exercise?
    //   curated    - is it worth asking? (lexeme_exercise_eligibility)
    //
    // The curated set is what makes "assemble `och`" disappear while "assemble
    // `ko`" stays: both are data-supported, only one teaches anything. It is
    // intersected rather than trusted outright, so a stale curated row can
    // never ask for an exercise the word's data cannot build.
    //
    // A word with no curated row falls back to capability alone - see
    // LexemeEligibilityRepository; that keeps newly ingested words teachable
    // before curation has run.
    public Set<String> eligibleKinds(WordContext ctx) {
        Set<String> eligible = new LinkedHashSet<>();
        for (ExerciseKind registered : exerciseKindRepository.findRegisteredFor(ctx.targetLang().name())) {
            ExerciseBuilder builder = buildersByKind.get(registered.getCode());
            // A registered kind with no builder is a deployment skew (row added,
            // bean not shipped). Skipping keeps sessions working rather than
            // failing the whole derivation for one unknown code.
            if (builder != null && builder.supports(ctx)) {
                eligible.add(registered.getCode());
            }
        }
        List<String> curated = lexemeEligibilityRepository.findEligible(
                ctx.lexeme().getId(), ctx.baseLang().name());
        if (curated != null && !curated.isEmpty()) {
            eligible.retainAll(curated);
        }
        return eligible;
    }

    // Up to maxCount exercises for one word, ONE PER KIND - a kind is never
    // repeated within a word's queue. That is why a word with only two
    // applicable kinds yields two exercises however high maxCount is, and why
    // mastery is now defined by kind coverage rather than a rep count: a fixed
    // numeric threshold could never be reached exactly by such a word.
    //
    // ORDERING IS DELIBERATE, not random (it used to be a shuffle):
    //   1. kinds answered WRONG most recently - the point of tracking failures
    //   2. kinds never attempted - progress toward covering the word
    //   3. kinds already passed - only to fill the remaining budget
    // Within a tier, registry sort_order keeps it deterministic, which also
    // makes sessions reproducible in tests.
    public List<ExerciseBuilder.GeneratedExercise> buildExerciseQueue(
            WordContext ctx,
            Set<String> allowedKinds,
            Collection<ListProgressKind> history,
            int maxCount,
            boolean isNew
    ) {
        Set<String> eligible = eligibleKinds(ctx);
        if (allowedKinds != null && !allowedKinds.isEmpty()) {
            eligible.retainAll(allowedKinds);
        }
        if (eligible.isEmpty()) {
            return List.of();
        }

        // A newly-introduced word's intro card displays its FULL paradigm;
        // produce_form's distractors are always sibling forms of that same
        // paradigm. Reordering isn't enough - ANY produce_form exercise this
        // session, anywhere in the queue, has its whole answer key sitting a few
        // items above it in the same response. Exclude it entirely for this
        // session; it's fair game from the word's next session onward, once the
        // card is no longer on screen. `translate` is a guaranteed fallback for
        // every word (data invariant: every lexeme has a translation whose
        // partner has a same-pos sibling), so this should never empty the pool;
        // the size()>1 check is a defensive fallback only - better to give a
        // word its one remaining kind than none at all.
        if (isNew && eligible.size() > 1) {
            eligible.remove(ExerciseKinds.PRODUCE_FORM);
        }

        Map<String, ListProgressKind> seen = history == null ? Map.of() : history.stream()
                .collect(Collectors.toMap(h -> h.getId().getKindCode(), Function.identity(), (a, b) -> a));

        List<String> ordered = new ArrayList<>(eligible);
        ordered.sort(Comparator.comparingInt(kind -> tier(seen.get(kind))));

        List<ExerciseBuilder.GeneratedExercise> queue = new ArrayList<>();
        for (String kind : ordered) {
            if (queue.size() >= maxCount) {
                break;
            }
            queue.add(buildersByKind.get(kind).build(ctx));
        }
        return queue;
    }

    // 0 = most urgent. Stable sort keeps registry order inside each tier.
    private int tier(ListProgressKind progress) {
        if (progress == null) {
            return 1;
        }
        if (Boolean.FALSE.equals(progress.getLastIsCorrect())) {
            return 0;
        }
        return progress.getCorrectCount() > 0 ? 2 : 1;
    }

    public String renderShapeOf(String kind) {
        return exerciseKindRepository.findById(kind)
                .map(ExerciseKind::getRenderShape)
                .orElse(ExerciseKinds.SHAPE_SINGLE_CHOICE);
    }
}
