package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.ListProgress;
import com.artgr.learner.data.entity.ListProgressId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ListProgressRepository extends JpaRepository<ListProgress, ListProgressId> {

    // The one and only "which words does this user have progress on" query -
    // used both for session candidate selection (SessionScheduler) and for
    // computing exercisesCompleted (below). Deliberately NOT time-filtered:
    // the app must never block practice with a due-date cooldown - see
    // SessionScheduler.selectCandidates.
    @Query("select lp from ListProgress lp where lp.id.userId = :userId and lp.id.listId = :listId")
    List<ListProgress> findByUserIdAndListId(@Param("userId") Long userId, @Param("listId") Long listId);

    // Mastery is stamped at session-complete (ListProgress.masteredAt), not
    // recomputed here: the test is "every applicable kind answered correctly
    // across >= 3 spaced sessions", which needs per-kind rows and per-word
    // applicability and cannot be expressed as a count over this table.
    @Query("select count(lp) from ListProgress lp "
            + "where lp.id.userId = :userId and lp.id.listId = :listId and lp.masteredAt is not null")
    long countMastered(@Param("userId") Long userId, @Param("listId") Long listId);

    // Distinct lexeme across ALL lists for this user ("words known" is not
    // list-scoped even though progress itself is - doc/app-info/MVP.md).
    @Query("select count(distinct lp.lexeme.id) from ListProgress lp "
            + "where lp.id.userId = :userId and lp.masteredAt is not null")
    long countDistinctMasteredLexemes(@Param("userId") Long userId);
}
