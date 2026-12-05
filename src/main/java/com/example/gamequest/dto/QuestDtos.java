package com.example.gamequest.dto;

import com.example.gamequest.entity.Quest;
import com.example.gamequest.entity.QuestDifficulty;
import jakarta.validation.constraints.*;

public final class QuestDtos {
    private QuestDtos() {}

    public record QuestRequest(@NotBlank @Size(max = 255) String title,
                               @NotNull QuestDifficulty difficulty,
                               @NotNull @Min(1) @Max(100) Integer passingScore,
                               @NotNull @PositiveOrZero Integer rewardPoints) {}

    public record QuestResponse(Long id, String title, QuestDifficulty difficulty,
                                int passingScore, int rewardPoints) {
        public static QuestResponse from(Quest quest) {
            return new QuestResponse(quest.getId(), quest.getTitle(), quest.getDifficulty(),
                    quest.getPassingScore(), quest.getRewardPoints());
        }
    }
}
