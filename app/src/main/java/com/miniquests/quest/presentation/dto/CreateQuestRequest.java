package com.miniquests.quest.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateQuestRequest(
        @Schema(description = "퀘스트 제목. 공백만 입력할 수 없고 최대 50자입니다.",
                example = "매일 물 한 잔 마시기",
                maxLength = 50,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 50)
        String title,
        
        @Schema(description = "퀘스트 설명",
                example = "하루에 물 한 잔을 마십니다.",
                nullable = true)
        String description
) {
}
