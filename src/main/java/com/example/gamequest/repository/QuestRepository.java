package com.example.gamequest.repository;

import com.example.gamequest.entity.Quest;
import com.example.gamequest.entity.QuestDifficulty;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface QuestRepository
        extends JpaRepository<Quest, Long> {

    List<Quest> findByDifficulty(QuestDifficulty difficulty);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quest q where q.id = :id")
    Optional<Quest> findForUpdate(Long id);
}
