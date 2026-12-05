package com.example.gamequest.service;

import com.example.gamequest.dto.QuestDtos.*;
import com.example.gamequest.entity.*;
import com.example.gamequest.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class QuestService {
    private final QuestRepository quests;
    private final QuestAttemptRepository attempts;

    public QuestService(QuestRepository quests, QuestAttemptRepository attempts) {
        this.quests = quests;
        this.attempts = attempts;
    }

    public List<QuestResponse> list(QuestDifficulty difficulty) {
        var result = difficulty == null ? quests.findAll(Sort.by("id")) : quests.findByDifficulty(difficulty);
        return result.stream().map(QuestResponse::from).toList();
    }

    public QuestResponse get(Long id) {
        return QuestResponse.from(quests.findById(id).orElseThrow(QuestService::missingQuest));
    }

    @Transactional
    public QuestResponse create(QuestRequest request) {
        var quest = new Quest();
        apply(quest, request);
        return QuestResponse.from(quests.save(quest));
    }

    @Transactional
    public QuestResponse update(Long id, QuestRequest request) {
        var quest = quests.findForUpdate(id).orElseThrow(QuestService::missingQuest);
        apply(quest, request);
        return QuestResponse.from(quest);
    }

    @Transactional
    public void delete(Long id) {
        var quest = quests.findForUpdate(id).orElseThrow(QuestService::missingQuest);
        if (attempts.countByParentId(id) > 0) {
            throw new ResponseStatusException(CONFLICT, "quest has attempts");
        }
        quests.delete(quest);
    }

    static ResponseStatusException missingQuest() {
        return new ResponseStatusException(NOT_FOUND, "quest not found");
    }

    private void apply(Quest quest, QuestRequest request) {
        quest.setTitle(request.title().strip());
        quest.setDifficulty(request.difficulty());
        quest.setPassingScore(request.passingScore());
        quest.setRewardPoints(request.rewardPoints());
    }
}
