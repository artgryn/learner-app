package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.ExerciseKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExerciseKindRepository extends JpaRepository<ExerciseKind, String> {

    List<ExerciseKind> findAllByOrderBySortOrderAsc();

    // Kinds registered for a target language. This is the TOP of the
    // containment chain - a word can only ever be asked a kind its target
    // language offers, and a list's allowed_exercises must be a subset of this.
    @Query(value = """
            SELECT k.* FROM exercise_kind k
              JOIN language_exercise_kind lek ON lek.kind_code = k.code
             WHERE lek.target_lang = :targetLang
             ORDER BY k.sort_order
            """, nativeQuery = true)
    List<ExerciseKind> findRegisteredFor(@Param("targetLang") String targetLang);
}
