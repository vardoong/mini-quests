package com.miniquests.user.presentation.dto;

import com.miniquests.user.domain.User;
import com.miniquests.user.domain.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

public record MeResponse(
        @Schema(description = "회원 ID", example = "1")
        Long id,

        @Schema(description = "회원 표시 이름", example = "홍길동")
        String displayName,

        @Schema(description = "회원 이메일. 등록되지 않은 경우 null입니다.",
                example = "user@example.com",
                nullable = true)
        String email,

        @Schema(description = "회원 상태", example = "ACTIVE")
        UserStatus status
) {
    public static MeResponse from(User user) {
        return new MeResponse(
                user.getId(),
                user.getDisplayName(),
                user.getEmail(),
                user.getStatus()
        );
    }
}
