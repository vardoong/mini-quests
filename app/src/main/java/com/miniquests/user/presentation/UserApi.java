package com.miniquests.user.presentation;

import com.miniquests.error.ErrorResponse;
import com.miniquests.user.presentation.dto.MeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(
        name = "[사용자] 회원",
        description = "로그인한 회원의 정보 조회"
)
@SecurityRequirement(name = "bearerAuth")
public interface UserApi {

    @Operation(
            summary = "내 정보 조회",
            description = "인증 토큰의 사용자 정보를 기준으로 회원 정보를 조회합니다. " +
                    "처음 요청한 사용자는 회원으로 등록된 뒤 응답합니다."
    )
    @ApiResponse(responseCode = "200", description = "회원 정보 조회 성공")
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰에 필수 사용자 정보가 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    MeResponse getMe(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt
    );
}
