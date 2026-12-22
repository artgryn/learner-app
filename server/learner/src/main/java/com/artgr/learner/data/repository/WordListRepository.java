package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.WordList;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WordListRepository extends JpaRepository<WordList, Long> {

    // "Supported combos are emergent from data" (doc/api/swagger.yaml /lists):
    // a list qualifies only if at least one of its words has a translation
    // into the base language - not a declared list of allowed pairs.
    //
    // `user_id IS NULL` is the CURATED-list filter that doc/app-info/Data/list.md
    // has always specified ("NULL = curated/global list; set = user- or
    // AI-generated") but that this query did not enforce. Without it the browse
    // catalog also served the 3,001-word "Swedish base 3000" ingestion fixture
    // as if it were a learnable list.
    @Query(value = """
            SELECT DISTINCT wl.* FROM list wl
            JOIN list_item li ON li.list_id = wl.id
            JOIN translation t ON t.lexeme_a = li.lexeme_id OR t.lexeme_b = li.lexeme_id
            JOIN lexeme other ON other.id = CASE WHEN t.lexeme_a = li.lexeme_id THEN t.lexeme_b ELSE t.lexeme_a END
            WHERE wl.target_lang = :target AND other.lang = :base
              AND wl.user_id IS NULL
            """, nativeQuery = true)
    List<WordList> findByTargetLangWithTranslationCoverage(@Param("target") String target, @Param("base") String base);
}
