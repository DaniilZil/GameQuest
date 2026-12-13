package com.example.gamequest.dto;

import com.example.gamequest.entity.QuestAttempt;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public final class AttemptDtos {
    private AttemptDtos() {}

    public record AttemptRequest(@NotNull(message = "score is required")
                                 @Min(value = 0, message = "score must be between 0 and 100")
                                 @Max(value = 100, message = "score must be between 0 and 100") Integer score,
                                 @NotNull(message = "completed is required") Boolean completed) {}

    public record AttemptResponse(Long id, Long questId, Long ownerId, String ownerUsername,
                                  LocalDateTime createdAt, int score, boolean completed) {
        public static AttemptResponse from(QuestAttempt attempt) {
            return new AttemptResponse(attempt.getId(), attempt.getParent().getId(),
                    attempt.getOwner().getId(), attempt.getOwner().getUsername(),
                    attempt.getCreatedAt(), attempt.getScore(), attempt.isCompleted());
        }
    }
}
