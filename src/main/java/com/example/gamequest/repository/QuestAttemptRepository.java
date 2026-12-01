package com.example.gamequest.repository;

import com.example.gamequest.entity.QuestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestAttemptRepository
        extends JpaRepository<QuestAttempt, Long> {

    List<QuestAttempt> findByParentId(Long parentId);

    List<QuestAttempt> findByOwnerId(Long ownerId);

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