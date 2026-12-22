package com.artgr.learner.data.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class CitationFormId implements Serializable {

    // char(2), matching language.code - mapped the same way as Language.code
    // and Lexeme.lang so Hibernate's schema validation sees bpchar, not varchar.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "lang", columnDefinition = "char(2)")
    private String lang;

    @Column(name = "pos")
    private String pos;

    public CitationFormId() {}

    public CitationFormId(String lang, String pos) {
        this.lang = lang;
        this.pos = pos;
    }

    public String getLang() { return lang; }
    public void setLang(String lang) { this.lang = lang; }
    public String getPos() { return pos; }
    public void setPos(String pos) { this.pos = pos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CitationFormId other)) return false;
        return Objects.equals(lang, other.lang) && Objects.equals(pos, other.pos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lang, pos);
    }
}
