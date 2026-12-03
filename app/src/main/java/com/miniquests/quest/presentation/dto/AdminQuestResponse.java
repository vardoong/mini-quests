package com.miniquests.quest.presentation.dto;

import com.miniquests.quest.domain.Quest;

public record AdminQuestResponse(
        Long questId,
        String title,
        String description,
        Boolean isActive
) {
    public static AdminQuestResponse from(Quest quest) {
        return new AdminQuestResponse(
                quest.getId(),
                quest.getTitle(),
                quest.getDescription(),
                quest.getIsActive()
        );
    }
}
