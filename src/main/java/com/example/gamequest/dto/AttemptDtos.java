package com.example.gamequest.dto;

import com.example.gamequest.entity.QuestAttempt;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public final class AttemptDtos {
    private AttemptDtos() {}

    public record AttemptRequest(@NotNull @Min(0) @Max(100) Integer score,
                                 @NotNull Boolean completed) {}

    public record AttemptResponse(Long id, Long questId, Long ownerId, String ownerUsername,
                                  LocalDateTime createdAt, int score, boolean completed) {
        public static AttemptResponse from(QuestAttempt attempt) {
            return new AttemptResponse(attempt.getId(), attempt.getParent().getId(),
                    attempt.getOwner().getId(), attempt.getOwner().getUsername(),
                    attempt.getCreatedAt(), attempt.getScore(), attempt.isCompleted());
        }
    }
}
