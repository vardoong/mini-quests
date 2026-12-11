package com.miniquests.quest.presentation;

import com.miniquests.dto.PageResponse;
import com.miniquests.error.ErrorResponse;
import com.miniquests.quest.presentation.dto.MyQuestResponse;
import com.miniquests.quest.presentation.dto.QuestResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(
        name = "[사용자] 퀘스트",
        description = "활성 퀘스트 조회, 시작·완료 및 내 퀘스트 조회"
)
@SecurityRequirement(name = "bearerAuth")
public interface QuestApi {

    @Operation(
            summary = "활성 퀘스트 목록 조회",
            description = "활성 퀘스트를 페이지 단위로 조회합니다. page는 0부터 시작하며 ID 오름차순으로 고정됩니다. " +
                    "정렬 요청은 지원하지 않습니다. size의 기본값과 제한은 해당 파라미터 설명을 참고하세요."
    )
    @ApiResponse(responseCode = "200", description = "활성 퀘스트 목록 조회 성공")
    @ApiResponse(responseCode = "400", description = "지원하지 않는 정렬 또는 잘못된 요청 값",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰 필수 정보가 누락됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    PageResponse<QuestResponse> findActiveQuests(
            @ParameterObject Pageable pageable
    );

    @Operation(summary = "활성 퀘스트 상세 조회")
    @ApiResponse(responseCode = "200", description = "활성 퀘스트 조회 성공")
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰 필수 정보가 누락됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "활성 퀘스트를 찾을 수 없음 (QUE-001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    QuestResponse findActiveQuest(
            @Parameter(description = "조회할 퀘스트 ID", example = "1")
            @PathVariable Long questId
    );

    @Operation(summary = "퀘스트 시작")
    @ApiResponse(responseCode = "204", description = "퀘스트 시작 성공")
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰 필수 정보가 누락됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "활성 퀘스트를 찾을 수 없음 (QUE-001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "이미 시작한 퀘스트 (QUE-002)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void startQuest(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "시작할 퀘스트 ID", example = "1")
            @PathVariable Long questId
    );

    @Operation(summary = "퀘스트 완료")
    @ApiResponse(responseCode = "204", description = "퀘스트 완료 성공")
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰 필수 정보가 누락됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "시작한 퀘스트를 찾을 수 없음 (QUE-003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "이미 완료한 퀘스트 (QUE-004)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void completeQuest(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "완료할 퀘스트 ID", example = "1")
            @PathVariable Long questId
    );

    @Operation(
            summary = "내 퀘스트 목록 조회",
            description = "로그인한 회원의 퀘스트를 페이지 단위로 조회합니다. page는 0부터 시작하며 " +
                    "시작 시각 내림차순, ID 내림차순으로 정렬됩니다. 정렬 요청은 지원하지 않습니다. " +
                    "size의 기본값과 제한은 해당 파라미터 설명을 참고하세요."
    )
    @ApiResponse(responseCode = "200", description = "내 퀘스트 목록 조회 성공")
    @ApiResponse(responseCode = "400", description = "지원하지 않는 정렬 또는 잘못된 요청 값",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증이 필요하거나 토큰 필수 정보가 누락됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    PageResponse<MyQuestResponse> findMyQuests(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @ParameterObject Pageable pageable
    );
}
