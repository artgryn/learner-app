package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Per-(user, list, word, kind) progress - the grain list_progress does not
// have. list_progress stays the word-level rollup that wordsMastered counts;
// this adds the kind dimension that two things need:
//   * mastery, now "every applicable kind answered correctly", which cannot be
//     answered by aggregate correct/wrong counters, and
//   * failure-aware scheduling, which has to know WHICH kind was failed.
//
// Same append-log-plus-rollup pattern the schema already uses: one INSERT into
// attempt plus one UPSERT here per answered exercise.
@Entity
@Table(name = "list_progress_kind")
public class ListProgressKind {

    @EmbeddedId
    private ListProgressKindId id;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "wrong_count", nullable = false)
    private int wrongCount;

    // Outcome of the most recent attempt of this kind. Read by the queue
    // ordering to surface failed kinds first. Also what a future "currently
    // knows" mastery rule would use; the current rule is monotonic
    // (correctCount > 0) so that a list stays reliably completable.
    @Column(name = "last_is_correct")
    private Boolean lastIsCorrect;

    // Distinct sessions this (word, kind) has appeared in. Stored rather than
    // derived because the >= 3 spaced-session gate reads it on every progress
    // query, and counting distinct session_id from attempt is exactly the
    // query this table exists to avoid.
    @Column(name = "sessions_seen", nullable = false)
    private int sessionsSeen;

    // Makes the sessions_seen increment idempotent within one session.
    @Column(name = "last_session_id")
    private Long lastSessionId;

    public ListProgressKindId getId() { return id; }
    public void setId(ListProgressKindId id) { this.id = id; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public int getWrongCount() { return wrongCount; }
    public void setWrongCount(int wrongCount) { this.wrongCount = wrongCount; }
    public Boolean getLastIsCorrect() { return lastIsCorrect; }
    public void setLastIsCorrect(Boolean lastIsCorrect) { this.lastIsCorrect = lastIsCorrect; }
    public int getSessionsSeen() { return sessionsSeen; }
    public void setSessionsSeen(int sessionsSeen) { this.sessionsSeen = sessionsSeen; }
    public Long getLastSessionId() { return lastSessionId; }
    public void setLastSessionId(Long lastSessionId) { this.lastSessionId = lastSessionId; }
}
