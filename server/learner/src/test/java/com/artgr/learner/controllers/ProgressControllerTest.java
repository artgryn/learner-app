package com.artgr.learner.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class ProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homeReturnsSeededDemoUserWithComputedProgress() throws Exception {
        mockMvc.perform(get("/me/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("demo@example.com"))
                .andExpect(jsonPath("$.enrollments.length()").value(1))
                .andExpect(jsonPath("$.enrollments[0].listId").value(1))
                .andExpect(jsonPath("$.enrollments[0].baseLang").value("en"))
                .andExpect(jsonPath("$.enrollments[0].targetLang").value("sv"))
                .andExpect(jsonPath("$.enrollments[0].status").value("active"))
                .andExpect(jsonPath("$.enrollments[0].totalWords").value(3))
                .andExpect(jsonPath("$.enrollments[0].wordsMastered").value(0))
                .andExpect(jsonPath("$.enrollments[0].exercisesCompleted").value(0))
                // Sum of each word's APPLICABLE kinds, not totalWords x a flat
                // threshold: hus (a gendered noun) supports all six, gå and jag
                // five each - no en_ett, since neither is a gendered noun.
                // 6 + 5 + 5 = 16.
                //
                // The fixture writes no lexeme_exercise_eligibility rows, so
                // this is the uncurated FALLBACK path: capability only. In the
                // dev database these words would be curated and `jag` would
                // lose assemble as a grammar word - deliberately not fixtured
                // here, so this assertion stays about the fallback.
                .andExpect(jsonPath("$.enrollments[0].exercisesNeeded").value(16))
                .andExpect(jsonPath("$.enrollments[0].sessions.done").value(0))
                .andExpect(jsonPath("$.resume.listId").value(1));
    }

    @Test
    void statsCountsDistinctMasteredWordsAndTodaysStreak() throws Exception {
        mockMvc.perform(get("/me/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wordsKnown").value(0))
                .andExpect(jsonPath("$.streakDays").value(0));
    }
}
