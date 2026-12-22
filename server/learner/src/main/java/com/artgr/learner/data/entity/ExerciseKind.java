package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// A registered exercise kind. Reference data, written by changesets rather
// than by the app.
//
// renderShape is the field that makes an open vocabulary usable: it tells a
// client how to DRAW a kind, so a client built today can render a kind added
// later. Without it, every new kind would still need a coordinated client
// release and the registry would buy nothing.
@Entity
@Table(name = "exercise_kind")
public class ExerciseKind {

    @Id
    @Column(name = "code")
    private String code;

    @Column(name = "render_shape", nullable = false)
    private String renderShape;

    // Grammatical property the target language must have (e.g. "gender").
    // NULL = no feature gate. Declarative for now: scoping is resolved from
    // language_exercise_kind, because there is no language-feature table yet.
    // When one lands, this is what it keys against.
    @Column(name = "requires_feature")
    private String requiresFeature;

    // TRUE = also needs a translation partner in the LEARNER'S base language,
    // so applicability depends on the language pair and cannot be answered by
    // a per-target registration alone.
    @Column(name = "needs_partner", nullable = false)
    private boolean needsPartner;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getRenderShape() { return renderShape; }
    public void setRenderShape(String renderShape) { this.renderShape = renderShape; }
    public String getRequiresFeature() { return requiresFeature; }
    public void setRequiresFeature(String requiresFeature) { this.requiresFeature = requiresFeature; }
    public boolean isNeedsPartner() { return needsPartner; }
    public void setNeedsPartner(boolean needsPartner) { this.needsPartner = needsPartner; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
