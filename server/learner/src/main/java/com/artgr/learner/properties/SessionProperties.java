package com.artgr.learner.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Session size/composition. Defaults here must stay in sync with
// application.yml.
//
// There is no masteryThreshold any more: mastery is "every applicable exercise
// kind answered correctly across >= 3 spaced sessions", so a word's target
// comes from its own data rather than from a global constant. The old constant
// was also the source of a real bug - 9 was not divisible by the 2 exercises a
// kind-poor word can actually earn, so those words overshot to 10 and needed
// five sessions instead of three.
//
// newWordsPerSession and reviewWordsPerSession drive SessionScheduler's word
// selection; exercisesPerWordPerSession paces how many of a word's remaining
// kinds are served per sitting.
@Component
@ConfigurationProperties(prefix = "app.session")
public class SessionProperties {

    private int newWordsPerSession = 9;
    // How many of a word's remaining applicable kinds to serve in one sitting -
    // an UPPER BOUND, not a quota. A word with fewer applicable kinds yields
    // fewer exercises, since a kind is never repeated within a word's queue.
    private int exercisesPerWordPerSession = 3;
    // Steady-state review demand: newWordsPerSession x (spaced sessions - 1),
    // i.e. 9 x 2 = 18. Below it the tail starves and estimatedTotalSessions
    // under-counts. See application.yml.
    private int reviewWordsPerSession = 18;
    public int getNewWordsPerSession() {
        return newWordsPerSession;
    }

    public void setNewWordsPerSession(int newWordsPerSession) {
        this.newWordsPerSession = newWordsPerSession;
    }

    public int getExercisesPerWordPerSession() {
        return exercisesPerWordPerSession;
    }

    public void setExercisesPerWordPerSession(int exercisesPerWordPerSession) {
        this.exercisesPerWordPerSession = exercisesPerWordPerSession;
    }

    public int getReviewWordsPerSession() {
        return reviewWordsPerSession;
    }

    public void setReviewWordsPerSession(int reviewWordsPerSession) {
        this.reviewWordsPerSession = reviewWordsPerSession;
    }

}
