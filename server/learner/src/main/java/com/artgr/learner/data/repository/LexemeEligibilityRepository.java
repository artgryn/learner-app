package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.ExerciseKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

// Per-word exercise applicability.
//
// TWO SOURCES, IN ORDER:
//   1. lexeme_exercise_eligibility - the CURATED set. Written by
//      ai_scripts/analyze_eligibility.py, which removes exercises that make no
//      sense for a given word even though its data supports them: assembling
//      "och" or "jag" from their own letters teaches nothing, while assembling
//      "ko" or "by" does. That is a judgement about the word, not a rule.
//   2. lexeme_eligibility_v - raw DATA CAPABILITY, used when a word has no
//      curated row yet.
//
// The fallback is deliberate: a newly ingested word (or a new language) has no
// curated row, and returning nothing for it would make it unteachable and zero
// its progress denominator. Capability is the safe default - it over-offers
// rather than under-offers.
public interface LexemeEligibilityRepository extends JpaRepository<ExerciseKind, String> {

    // UNNEST rather than returning the text[] column: a native query mapping
    // text[] -> String[] came back EMPTY instead of failing, and mastery reads
    // an empty applicable set as "nothing applies", so mastery was silently
    // never granted.
    @Query(value = """
            SELECT unnest(coalesce(
                     (SELECT e.eligible FROM lexeme_exercise_eligibility e
                       WHERE e.lexeme_id = :lexemeId AND e.base_lang = :baseLang),
                     (SELECT v.eligible FROM lexeme_eligibility_v v
                       WHERE v.lexeme_id = :lexemeId AND v.base_lang = :baseLang)))
            """, nativeQuery = true)
    List<String> findEligible(@Param("lexemeId") Long lexemeId, @Param("baseLang") String baseLang);

    // The mastery denominator for a whole list: every word's applicable kinds,
    // intersected with the target language's registrations and the curator's
    // allowed_exercises. One query rather than a per-word loop because the home
    // screen needs it for every enrollment.
    @Query(value = """
            SELECT coalesce(sum(cardinality(effective)), 0) FROM (
              SELECT ARRAY(
                       SELECT unnest(coalesce(e.eligible, v.eligible))
                       INTERSECT SELECT lek.kind_code
                                   FROM language_exercise_kind lek
                                  WHERE lek.target_lang = l.target_lang
                       INTERSECT SELECT unnest(coalesce(l.allowed_exercises,
                                                        ARRAY(SELECT code FROM exercise_kind)))
                     ) AS effective
                FROM list_item li
                JOIN list l ON l.id = li.list_id
                JOIN lexeme_eligibility_v v
                  ON v.lexeme_id = li.lexeme_id AND v.base_lang = :baseLang
                LEFT JOIN lexeme_exercise_eligibility e
                  ON e.lexeme_id = li.lexeme_id AND e.base_lang = :baseLang
               WHERE li.list_id = :listId
            ) s
            """, nativeQuery = true)
    long sumApplicableKinds(@Param("listId") Long listId, @Param("baseLang") String baseLang);

    // What a list will ACTUALLY generate: the union over its words after both
    // intersections. This is what the catalog publishes - not
    // list.allowed_exercises, which is editorial intent and says nothing about
    // whether any word in the list can support it.
    @Query(value = """
            SELECT DISTINCT k FROM (
              SELECT unnest(ARRAY(
                       SELECT unnest(coalesce(e.eligible, v.eligible))
                       INTERSECT SELECT lek.kind_code
                                   FROM language_exercise_kind lek
                                  WHERE lek.target_lang = l.target_lang
                       INTERSECT SELECT unnest(coalesce(l.allowed_exercises,
                                                        ARRAY(SELECT code FROM exercise_kind)))
                     )) AS k
                FROM list_item li
                JOIN list l ON l.id = li.list_id
                JOIN lexeme_eligibility_v v
                  ON v.lexeme_id = li.lexeme_id AND v.base_lang = :baseLang
                LEFT JOIN lexeme_exercise_eligibility e
                  ON e.lexeme_id = li.lexeme_id AND e.base_lang = :baseLang
               WHERE li.list_id = :listId
            ) s
            """, nativeQuery = true)
    List<String> findAchievableKinds(@Param("listId") Long listId, @Param("baseLang") String baseLang);
}
