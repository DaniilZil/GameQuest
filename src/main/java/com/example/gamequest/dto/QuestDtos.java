package com.example.gamequest.dto;

import com.example.gamequest.entity.Quest;
import com.example.gamequest.entity.QuestDifficulty;
import jakarta.validation.constraints.*;

public final class QuestDtos {
    private QuestDtos() {}

    public record QuestRequest(@NotBlank(message = "title is required")
                               @Size(max = 255, message = "title must be at most 255 characters") String title,
                               @NotNull(message = "difficulty is required") QuestDifficulty difficulty,
                               @NotNull(message = "passingScore is required")
                               @Min(value = 1, message = "passingScore must be between 1 and 100")
                               @Max(value = 100, message = "passingScore must be between 1 and 100") Integer passingScore,
                               @NotNull(message = "rewardPoints is required")
                               @PositiveOrZero(message = "rewardPoints must not be negative") Integer rewardPoints) {}

    public record QuestResponse(Long id, String title, QuestDifficulty difficulty,
                                int passingScore, int rewardPoints) {
        public static QuestResponse from(Quest quest) {
            return new QuestResponse(quest.getId(), quest.getTitle(), quest.getDifficulty(),
                    quest.getPassingScore(), quest.getRewardPoints());
        }
    }
}
