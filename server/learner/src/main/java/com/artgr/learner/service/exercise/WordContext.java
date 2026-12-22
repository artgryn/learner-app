package com.artgr.learner.service.exercise;

import com.artgr.learner.data.entity.Lexeme;
import com.artgr.learner.data.entity.Translation;
import com.artgr.learner.data.entity.WordForm;
import com.artgr.learner.data.enums.LanguageCode;

import java.util.List;

// Everything a builder needs to decide applicability and build an exercise for
// one word. Passed as a unit so adding a new input (a language feature flag, a
// learner's history) is one field here rather than a signature change across
// every builder.
public record WordContext(
        Lexeme lexeme,
        List<WordForm> forms,
        List<Translation> translations,
        LanguageCode targetLang,
        LanguageCode baseLang
) {
}
