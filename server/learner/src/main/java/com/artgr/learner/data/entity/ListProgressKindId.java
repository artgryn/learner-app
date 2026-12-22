package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ListProgressKindId implements Serializable {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "list_id")
    private Long listId;

    @Column(name = "lexeme_id")
    private Long lexemeId;

    @Column(name = "kind_code")
    private String kindCode;

    public ListProgressKindId() {}

    public ListProgressKindId(Long userId, Long listId, Long lexemeId, String kindCode) {
        this.userId = userId;
        this.listId = listId;
        this.lexemeId = lexemeId;
        this.kindCode = kindCode;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getListId() { return listId; }
    public void setListId(Long listId) { this.listId = listId; }
    public Long getLexemeId() { return lexemeId; }
    public void setLexemeId(Long lexemeId) { this.lexemeId = lexemeId; }
    public String getKindCode() { return kindCode; }
    public void setKindCode(String kindCode) { this.kindCode = kindCode; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ListProgressKindId other)) return false;
        return Objects.equals(userId, other.userId)
                && Objects.equals(listId, other.listId)
                && Objects.equals(lexemeId, other.lexemeId)
                && Objects.equals(kindCode, other.kindCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, listId, lexemeId, kindCode);
    }
}
