package com.example.gamequest.repository;

import com.example.gamequest.entity.QuestAttempt;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface QuestAttemptRepository
        extends JpaRepository<QuestAttempt, Long> {

    @EntityGraph(attributePaths = {"parent", "owner"})
    List<QuestAttempt> findByParentIdOrderById(Long parentId);

    @EntityGraph(attributePaths = {"parent", "owner"})
    List<QuestAttempt> findByOwnerIdOrderById(Long ownerId);

    @Query("select a.parent.id from QuestAttempt a where a.id = :id")
    Optional<Long> findQuestId(Long id);

    long countByParentId(Long parentId);

    boolean existsByParentIdAndOwnerIdAndCompletedTrue(
            Long parentId,
            Long ownerId
    );

    boolean existsByParentIdAndOwnerIdAndCompletedTrueAndIdNot(
            Long parentId,
            Long ownerId,
            Long id
    );
}
