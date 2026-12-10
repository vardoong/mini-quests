package com.miniquests.quest.presentation.dto;

import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.domain.UserQuestStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record MyQuestResponse(
        @Schema(description = "퀘스트 ID", example = "1")
        Long questId,
        @Schema(description = "퀘스트 제목", example = "매일 물 한 잔 마시기")
        String title,
        @Schema(description = "회원의 퀘스트 진행 상태", example = "IN_PROGRESS")
        UserQuestStatus userQuestStatus,
        @Schema(description = "퀘스트 시작 시각", example = "2026-12-10T09:00:00Z")
        Instant startedAt,
        @Schema(description = "퀘스트 완료 시각. 미완료이면 null입니다.", example = "2026-12-10T10:00:00Z", nullable = true)
        Instant completedAt
) {
    public static MyQuestResponse from(UserQuest userQuest) {
        return new MyQuestResponse(
                userQuest.getQuest().getId(),
                userQuest.getQuest().getTitle(),
                userQuest.getStatus(),
                userQuest.getStartedAt(),
                userQuest.getCompletedAt()
        );
    }
}
