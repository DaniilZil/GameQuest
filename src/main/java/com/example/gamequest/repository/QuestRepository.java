package com.example.gamequest.repository;

import com.example.gamequest.entity.Quest;
import com.example.gamequest.entity.QuestDifficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestRepository
        extends JpaRepository<Quest, Long> {

    List<Quest> findByDifficulty(QuestDifficulty difficulty);
}