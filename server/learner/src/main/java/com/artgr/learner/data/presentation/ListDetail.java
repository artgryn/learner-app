package com.artgr.learner.data.presentation;

import com.artgr.learner.data.enums.LanguageCode;

import java.util.List;

public record ListDetail(
        Long listId,
        String name,
        String topicGroup,
        String description,
        LanguageCode targetLang,
        Integer totalWords,
        // The kinds this list will ACTUALLY generate: the union over its words
        // of (word applicability INTERSECT language registrations INTERSECT the
        // curator's allowed_exercises). Deliberately not list.allowed_exercises,
        // which is editorial intent - publishing that told clients a numbers
        // list practises gender choice.
        List<String> practisedExercises
) {
}
