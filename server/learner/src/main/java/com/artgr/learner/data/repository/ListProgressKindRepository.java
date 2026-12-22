package com.artgr.learner.data.repository;

import com.artgr.learner.data.entity.ListProgressKind;
import com.artgr.learner.data.entity.ListProgressKindId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ListProgressKindRepository extends JpaRepository<ListProgressKind, ListProgressKindId> {

    List<ListProgressKind> findByIdUserIdAndIdListId(Long userId, Long listId);

    List<ListProgressKind> findByIdUserIdAndIdListIdAndIdLexemeId(Long userId, Long listId, Long lexemeId);
}
