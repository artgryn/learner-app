package com.artgr.learner.data.presentation;

import com.artgr.learner.data.enums.LanguageCode;

public record ListSummary(
        Long listId,
        String name,
        // Catalog grouping for browse ("Essentials", "Food & drink") - the
        // catalog screen groups cards by this.
        String topicGroup,
        // One-line summary for the card.
        String description,
        LanguageCode targetLang,
        Integer totalWords
) {
}
