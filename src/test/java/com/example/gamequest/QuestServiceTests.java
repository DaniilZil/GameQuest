package com.example.gamequest;

import com.example.gamequest.dto.AttemptDtos.AttemptRequest;
import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.entity.*;
import com.example.gamequest.error.*;
import com.example.gamequest.repository.*;
import com.example.gamequest.service.AttemptService;
import com.example.gamequest.service.QuestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Service tests use fake repositories; no Spring context or MySQL is needed.
class QuestServiceTests {
    private static final Account MINA = new Account(2L, "mina", Role.USER);
    private static final Account OMAR = new Account(3L, "omar", Role.USER);
    private static final Account ADMIN = new Account(1L, "admin", Role.ADMIN);
    private QuestAttemptRepository attempts;
    private QuestRepository quests;
    private AppUserRepository users;
    private AttemptService attemptService;
    private QuestService questService;
    private Quest quest;
    private AppUser mina;
    private AppUser omar;

    @BeforeEach
    void setUp() {
        attempts = mock(QuestAttemptRepository.class);
        quests = mock(QuestRepository.class);
        users = mock(AppUserRepository.class);
        attemptService = new AttemptService(attempts, quests, users);
        questService = new QuestService(quests, attempts);
        quest = new Quest();
        ReflectionTestUtils.setField(quest, "id", 1L);
        quest.setPassingScore(60);
        mina = account(MINA);
        omar = account(OMAR);
        when(quests.findForUpdate(1L)).thenReturn(Optional.of(quest));
    }

    private AppUser account(Account account) {
        AppUser user = new AppUser();
        ReflectionTestUtils.setField(user, "id", account.id());
        user.setUsername(account.username());
        user.setRole(account.role());
        return user;
    }

    private QuestAttempt existing(long id, AppUser owner, int score, boolean completed) {
        QuestAttempt attempt = new QuestAttempt();
        ReflectionTestUtils.setField(attempt, "id", id);
        attempt.setParent(quest);
        attempt.setOwner(owner);
        attempt.setCreatedAt(LocalDateTime.of(2026, 11, 29, 10, 0));
        attempt.setScore(score);
        attempt.setCompleted(completed);
        when(attempts.findQuestId(id)).thenReturn(Optional.of(1L));
        when(attempts.findById(id)).thenReturn(Optional.of(attempt));
        return attempt;
    }

    private void allowSave(AppUser owner) {
        when(users.getReferenceById(owner.getId())).thenReturn(owner);
        when(attempts.save(any(QuestAttempt.class))).thenAnswer(call -> {
            QuestAttempt attempt = call.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 8L);
            return attempt;
        });
    }

    @Test
    void secondCompletionOfSameQuestIsRefused() {
        when(attempts.existsByParentIdAndOwnerIdAndCompletedTrue(1L, 2L)).thenReturn(true);
        var failure = assertThrows(ConflictException.class,
                () -> attemptService.create(1L, MINA, new AttemptRequest(95, true)));
        assertEquals("a completed attempt already exists for quest 1", failure.getMessage());
        verify(attempts, never()).save(any());
    }

    @Test
    void editingAnUnfinishedAttemptAlsoChecksOtherCompletions() {
        var original = existing(2L, mina, 45, false);
        when(attempts.existsByParentIdAndOwnerIdAndCompletedTrueAndIdNot(1L, 2L, 2L)).thenReturn(true);
        var failure = assertThrows(ConflictException.class,
                () -> attemptService.update(2L, MINA, new AttemptRequest(95, true)));
        assertEquals("a completed attempt already exists for quest 1", failure.getMessage());
        assertEquals(45, original.getScore());
        assertFalse(original.isCompleted());
    }

    @Test
    void completedAttemptCanBeEditedWithoutCountingItself() {
        var original = existing(1L, mina, 85, true);
        var time = original.getCreatedAt();
        var edited = attemptService.update(1L, MINA, new AttemptRequest(90, true));
        verify(attempts).existsByParentIdAndOwnerIdAndCompletedTrueAndIdNot(1L, 2L, 1L);
        verify(attempts, never()).existsByParentIdAndOwnerIdAndCompletedTrue(any(), any());
        assertEquals(90, edited.score());
        assertTrue(edited.completed());
        assertEquals(1L, edited.questId());
        assertEquals(MINA.id(), edited.ownerId());
        assertEquals(time, edited.createdAt());
    }

    @Test
    void completionBelowPassingScoreIsRefusedOnCreate() {
        var failure = assertThrows(BadRequestException.class,
                () -> attemptService.create(1L, OMAR, new AttemptRequest(40, true)));
        assertEquals("completed requires score at least the quest passingScore", failure.getMessage());
        verify(attempts, never()).save(any());
    }

    @Test
    void completionBelowPassingScoreIsRefusedOnUpdate() {
        var original = existing(5L, omar, 40, false);
        var failure = assertThrows(BadRequestException.class,
                () -> attemptService.update(5L, OMAR, new AttemptRequest(59, true)));
        assertEquals("completed requires score at least the quest passingScore", failure.getMessage());
        assertEquals(40, original.getScore());
    }

    @Test
    void anotherOwnerMayCompleteAtExactlyThePassingScore() {
        allowSave(omar);
        var created = attemptService.create(1L, OMAR, new AttemptRequest(60, true));
        assertEquals(8L, created.id());
        assertEquals(OMAR.id(), created.ownerId());
        assertTrue(created.completed());
    }

    @Test
    void highScoreDoesNotOverrideClientSubmittedFalse() {
        allowSave(mina);
        var created = attemptService.create(1L, MINA, new AttemptRequest(100, false));
        assertFalse(created.completed());
        verify(attempts, never()).existsByParentIdAndOwnerIdAndCompletedTrue(any(), any());
    }

    @Test
    void adminCannotEditAnotherPlayersAttempt() {
        existing(1L, mina, 85, true);
        assertThrows(ForbiddenException.class,
                () -> attemptService.update(1L, ADMIN, new AttemptRequest(90, true)));
    }

    @Test
    void questWithAttemptsCannotBeDeleted() {
        when(attempts.countByParentId(1L)).thenReturn(3L);
        var failure = assertThrows(ConflictException.class, () -> questService.delete(1L));
        assertEquals("quest has attempts", failure.getMessage());
        verify(quests, never()).delete(any());
    }
}
