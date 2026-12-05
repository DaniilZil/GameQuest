package com.example.gamequest.service;

import com.example.gamequest.dto.AttemptDtos.*;
import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.entity.*;
import com.example.gamequest.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class AttemptService {
    private final QuestAttemptRepository attempts;
    private final QuestRepository quests;
    private final AppUserRepository users;

    public AttemptService(QuestAttemptRepository attempts, QuestRepository quests, AppUserRepository users) {
        this.attempts = attempts;
        this.quests = quests;
        this.users = users;
    }

    public List<AttemptResponse> forQuest(Long questId) {
        if (!quests.existsById(questId)) {
            throw QuestService.missingQuest();
        }
        return attempts.findByParentIdOrderById(questId).stream().map(AttemptResponse::from).toList();
    }

    public List<AttemptResponse> mine(Account actor) {
        return attempts.findByOwnerIdOrderById(actor.id()).stream().map(AttemptResponse::from).toList();
    }

    public AttemptResponse get(Long id, Account actor) {
        var attempt = findAttempt(id);
        requireOwnerOrAdmin(attempt, actor);
        return AttemptResponse.from(attempt);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AttemptResponse create(Long questId, Account actor, AttemptRequest request) {
        var quest = quests.findForUpdate(questId).orElseThrow(QuestService::missingQuest);
        validateCompletion(quest, actor.id(), null, request);
        var attempt = new QuestAttempt();
        attempt.setParent(quest);
        attempt.setOwner(users.getReferenceById(actor.id()));
        attempt.setCreatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        attempt.setScore(request.score());
        attempt.setCompleted(request.completed());
        return AttemptResponse.from(attempts.save(attempt));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AttemptResponse update(Long id, Account actor, AttemptRequest request) {
        var attempt = findForChange(id);
        if (!attempt.getOwner().getId().equals(actor.id())) {
            throw new ResponseStatusException(FORBIDDEN, "only the owner can edit this attempt");
        }
        validateCompletion(attempt.getParent(), actor.id(), id, request);
        attempt.setScore(request.score());
        attempt.setCompleted(request.completed());
        return AttemptResponse.from(attempt);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long id, Account actor) {
        var attempt = findForChange(id);
        requireOwnerOrAdmin(attempt, actor);
        attempts.delete(attempt);
    }

    private void validateCompletion(Quest quest, Long ownerId, Long currentId, AttemptRequest request) {
        if (!request.completed()) {
            return;
        }
        if (request.score() < quest.getPassingScore()) {
            throw new ResponseStatusException(BAD_REQUEST, "completed requires score at least the quest passingScore");
        }
        boolean duplicate = currentId == null
                ? attempts.existsByParentIdAndOwnerIdAndCompletedTrue(quest.getId(), ownerId)
                : attempts.existsByParentIdAndOwnerIdAndCompletedTrueAndIdNot(quest.getId(), ownerId, currentId);
        if (duplicate) {
            throw new ResponseStatusException(CONFLICT, "a completed attempt already exists for quest " + quest.getId());
        }
    }

    private QuestAttempt findForChange(Long id) {
        // Lock the parent first on every write so two requests cannot both pass rule A.
        var questId = attempts.findQuestId(id).orElseThrow(AttemptService::missingAttempt);
        quests.findForUpdate(questId).orElseThrow(AttemptService::missingAttempt);
        return findAttempt(id);
    }

    private QuestAttempt findAttempt(Long id) {
        return attempts.findById(id).orElseThrow(AttemptService::missingAttempt);
    }

    private static ResponseStatusException missingAttempt() {
        return new ResponseStatusException(NOT_FOUND, "attempt not found");
    }

    private void requireOwnerOrAdmin(QuestAttempt attempt, Account actor) {
        if (!attempt.getOwner().getId().equals(actor.id()) && actor.role() != Role.ADMIN) {
            throw new ResponseStatusException(FORBIDDEN, "owner or admin access required");
        }
    }
}
