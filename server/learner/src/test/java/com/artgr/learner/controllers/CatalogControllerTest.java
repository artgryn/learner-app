package com.artgr.learner.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void languagesReturnsSeededLanguages() throws Exception {
        mockMvc.perform(get("/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='sv')]").exists())
                .andExpect(jsonPath("$[?(@.code=='en')]").exists());
    }

    @Test
    void listsAreFilteredByTranslationCoverage() throws Exception {
        mockMvc.perform(get("/lists").param("target", "sv").param("base", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/lists").param("target", "sv").param("base", "ru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listsRequiresBothParams() throws Exception {
        mockMvc.perform(get("/lists").param("target", "sv"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void listDetailReturns404ForUnknownList() throws Exception {
        mockMvc.perform(get("/lists/9999?base=en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void listDetailPublishesOnlyKindsTheListCanActuallyGenerate() throws Exception {
        // list 2 permits {en_ett, translate} and its single word is a gendered
        // noun with a translation, so both are achievable.
        mockMvc.perform(get("/lists/2?base=en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWords").value(1))
                .andExpect(jsonPath("$.practisedExercises.length()").value(2));
    }

    @Test
    void unrestrictedListPublishesTheKindsItsWordsSupportNotAllSix() throws Exception {
        // allowed_exercises is NULL here. The old response reported all six
        // kinds, which was editorial intent dressed as capability; now it
        // reports what the list's three words can actually be asked.
        mockMvc.perform(get("/lists/1?base=en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWords").value(3))
                .andExpect(jsonPath("$.practisedExercises").isArray())
                .andExpect(jsonPath("$.practisedExercises", hasItem("translate")));
    }

    @Test
    void exerciseKindsExposesRenderShapesForClientForwardCompatibility() throws Exception {
        mockMvc.perform(get("/exercise-kinds"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].code").value("translate"))
                .andExpect(jsonPath("$[0].renderAs").value("single_choice"));
    }
}
