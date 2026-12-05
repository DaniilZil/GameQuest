package com.example.gamequest;

import com.example.gamequest.dto.AttemptDtos.AttemptRequest;
import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.entity.Role;
import com.example.gamequest.service.AttemptService;
import com.example.gamequest.service.QuestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.HttpStatus.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestServiceTests {
    private static final Account MINA = new Account(2L, "mina", Role.USER);
    private static final Account OMAR = new Account(3L, "omar", Role.USER);
    private static final Account ADMIN = new Account(1L, "admin", Role.ADMIN);

    @Autowired AttemptService attempts;
    @Autowired QuestService quests;

    @Test
    void secondCompletionOfSameQuestIsRefused() {
        var failure = catchThrowableOfType(ResponseStatusException.class,
                () -> attempts.create(1L, MINA, new AttemptRequest(95, true)));
        assertThat(failure.getStatusCode()).isEqualTo(CONFLICT);
        assertThat(failure.getReason()).isEqualTo("a completed attempt already exists for quest 1");
    }

    @Test
    void editingAnUnfinishedAttemptAlsoChecksOtherCompletions() {
        var failure = catchThrowableOfType(ResponseStatusException.class,
                () -> attempts.update(2L, MINA, new AttemptRequest(95, true)));
        assertThat(failure.getStatusCode()).isEqualTo(CONFLICT);
        assertThat(failure.getReason()).isEqualTo("a completed attempt already exists for quest 1");
    }

    @Test
    void completedAttemptCanBeEditedWithoutCountingItself() {
        var original = attempts.get(1L, MINA);
        var edited = attempts.update(1L, MINA, new AttemptRequest(90, true));
        assertThat(edited.score()).isEqualTo(90);
        assertThat(edited.completed()).isTrue();
        assertThat(edited.questId()).isEqualTo(original.questId());
        assertThat(edited.ownerId()).isEqualTo(original.ownerId());
        assertThat(edited.createdAt()).isEqualTo(original.createdAt());
    }

    @Test
    void completionBelowPassingScoreIsRefusedOnCreate() {
        var failure = catchThrowableOfType(ResponseStatusException.class,
                () -> attempts.create(1L, OMAR, new AttemptRequest(40, true)));
        assertThat(failure.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(failure.getReason()).isEqualTo("completed requires score at least the quest passingScore");
    }

    @Test
    void completionBelowPassingScoreIsRefusedOnUpdate() {
        var failure = catchThrowableOfType(ResponseStatusException.class,
                () -> attempts.update(5L, OMAR, new AttemptRequest(59, true)));
        assertThat(failure.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(failure.getReason()).isEqualTo("completed requires score at least the quest passingScore");
    }

    @Test
    void anotherOwnerMayCompleteAtExactlyThePassingScore() {
        var created = attempts.create(1L, OMAR, new AttemptRequest(60, true));
        assertThat(created.id()).isPositive();
        assertThat(created.ownerId()).isEqualTo(OMAR.id());
        assertThat(created.completed()).isTrue();
    }

    @Test
    void highScoreDoesNotOverrideClientSubmittedFalse() {
        var created = attempts.create(1L, MINA, new AttemptRequest(100, false));
        assertThat(created.completed()).isFalse();
    }

    @Test
    void adminCannotEditAnotherPlayersAttempt() {
        var failure = catchThrowableOfType(ResponseStatusException.class,
                () -> attempts.update(1L, ADMIN, new AttemptRequest(90, true)));
        assertThat(failure.getStatusCode()).isEqualTo(FORBIDDEN);
    }

    @Test
    void questWithAttemptsCannotBeDeleted() {
        var failure = catchThrowableOfType(ResponseStatusException.class, () -> quests.delete(1L));
        assertThat(failure.getStatusCode()).isEqualTo(CONFLICT);
        assertThat(failure.getReason()).isEqualTo("quest has attempts");
    }
}
