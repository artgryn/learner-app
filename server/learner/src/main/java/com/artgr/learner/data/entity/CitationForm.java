package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Which form_type is the citation (headword) form for a (language, pos).
// Reference data; replaces the hardcoded map CitationFormResolver used to
// carry, so adding a language is a row rather than a code change.
//
// NO ROW MEANS NO CITATION CONVENTION, and that is load-bearing rather than
// missing data: base_form and produce_form are only offered when a convention
// exists, because without one every form counts as non-citation and the prompt
// can display the very answer it is asking for. Uninflected parts of speech
// (adverb, preposition, conjunction, interjection) legitimately have no row.
@Entity
@Table(name = "citation_form")
public class CitationForm {

    @EmbeddedId
    private CitationFormId id;

    @Column(name = "form_type", nullable = false)
    private String formType;

    public CitationFormId getId() { return id; }
    public void setId(CitationFormId id) { this.id = id; }
    public String getFormType() { return formType; }
    public void setFormType(String formType) { this.formType = formType; }
}
