package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Set;

// Table is named "list"; entity is WordList to avoid clashing with java.util.List.
@Entity
@Table(name = "list")
public class WordList {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_lang", nullable = false, columnDefinition = "char(2)")
    private Language targetLang;

    // NULL = curated/global list; set = user- or AI-generated (post-MVP).
    // No FK constraint in 01_schema.sql - column is reserved, not yet enforced.
    @Column(name = "user_id")
    private Long userId;

    // Editorial restriction, NOT capability: what a curator PERMITS here.
    // NULL = every registered kind. It says nothing about whether any word in
    // the list can support a named kind, so a value naming kinds no word
    // supports yields an unteachable list - which is why the catalog publishes
    // the achievable set instead of this, and why writes should be validated.
    // Authored catalog content from topic_list_catalog.csv, not generated.
    @Column(name = "description")
    private String description;

    // Catalog grouping for browse ("Essentials", "Food & drink"). Flat text
    // rather than an FK - the groups are an editorial arrangement of the
    // catalog, not an entity with its own identity.
    @Column(name = "topic_group")
    private String topicGroup;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "allowed_exercises", columnDefinition = "text[]")
    private Set<String> allowedExercises;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Language getTargetLang() { return targetLang; }
    public void setTargetLang(Language targetLang) { this.targetLang = targetLang; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTopicGroup() { return topicGroup; }
    public void setTopicGroup(String topicGroup) { this.topicGroup = topicGroup; }

    public Set<String> getAllowedExercises() { return allowedExercises; }
    public void setAllowedExercises(Set<String> allowedExercises) { this.allowedExercises = allowedExercises; }
}
