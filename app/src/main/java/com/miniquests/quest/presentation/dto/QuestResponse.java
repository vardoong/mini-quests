package com.miniquests.quest.presentation.dto;

import com.miniquests.quest.domain.Quest;
import io.swagger.v3.oas.annotations.media.Schema;

public record QuestResponse(
        @Schema(description = "퀘스트 ID", example = "1")
        Long id,
        @Schema(description = "퀘스트 제목", example = "매일 물 한 잔 마시기")
        String title,
        @Schema(description = "퀘스트 설명", example = "하루에 물 한 잔을 마십니다.")
        String description
) {
    public static QuestResponse from(Quest quest) {
        return new QuestResponse(
                quest.getId(),
                quest.getTitle(),
                quest.getDescription()
        );
    }
}
