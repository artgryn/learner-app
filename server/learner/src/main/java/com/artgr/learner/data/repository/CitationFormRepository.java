package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.CitationForm;
import com.artgr.learner.data.entity.CitationFormId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitationFormRepository extends JpaRepository<CitationForm, CitationFormId> {
}
