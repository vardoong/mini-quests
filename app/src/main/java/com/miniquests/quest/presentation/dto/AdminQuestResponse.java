package com.miniquests.quest.presentation.dto;

import com.miniquests.quest.domain.Quest;
import io.swagger.v3.oas.annotations.media.Schema;

public record AdminQuestResponse(
        @Schema(description = "퀘스트 ID",
                example = "1")
        Long questId,

        @Schema(description = "퀘스트 제목",
                example = "매일 물 한 잔 마시기",
                maxLength = 50)
        String title,

        @Schema(description = "퀘스트 설명",
                example = "하루에 물 한 잔을 마십니다.")
        String description,

        @Schema(description = "퀘스트 활성 여부",
                example = "true")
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
