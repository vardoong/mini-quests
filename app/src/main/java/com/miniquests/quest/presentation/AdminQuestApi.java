package com.miniquests.quest.presentation;

import com.miniquests.dto.PageResponse;
import com.miniquests.error.ErrorResponse;
import com.miniquests.quest.presentation.dto.AdminQuestResponse;
import com.miniquests.quest.presentation.dto.CreateQuestRequest;
import com.miniquests.quest.presentation.dto.PutQuestRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(
        name = "[관리자] 퀘스트",
        description = "[관리자] 퀘스트 등록, 목록 조회, 수정, 활성화, 비활성화"
)
@SecurityRequirement(name = "bearerAuth")
public interface AdminQuestApi {

    @Operation(summary = "퀘스트 등록")
    @ApiResponse(responseCode = "201", description = "퀘스트 등록 성공")
    @ApiResponse(responseCode = "400", description = "요청 데이터 검증 실패",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증되지 않은 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자 권한 부족 또는 정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ResponseStatus(HttpStatus.CREATED)
    AdminQuestResponse create(
            @Valid @RequestBody CreateQuestRequest req
    );

    @Operation(summary = "퀘스트 활성화",
            description = "퀘스트ID로 퀘스트를 활성화 처리합니다."
    )
    @ApiResponse(responseCode = "204", description = "퀘스트 활성화 성공")
    @ApiResponse(responseCode = "401", description = "인증되지 않은 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자 권한 부족 또는 정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "다른 요청에서 퀘스트가 먼저 변경됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "퀘스트를 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    void activate(
            @PathVariable Long questId
    );

    @Operation(summary = "퀘스트 목록 조회",
            description = "퀘스트를 페이지 단위로 조회합니다.<br/>" +
                    "page는 0부터 시작하며 기본 page는 0입니다. size의 기본값과 제한은 해당 파라미터 설명을 참고하세요.<br/>" +
                    "isActive로 활성 여부를 필터링할 수 있습니다.<br/>" +
                    "sort는 id, title, isActive를 지원하고 기본 정렬은 id 오름차순입니다.<br/>" +
                    "정렬 기준이 같은 항목은 id 오름차순으로 정렬됩니다.<br/>"
    )
    @ApiResponse(responseCode = "200", description = "퀘스트 목록 조회 성공")
    @ApiResponse(responseCode = "400", description = "지원하지 않는 정렬 또는 잘못된 요청 값",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증되지 않은 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자 권한 부족 또는 정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    PageResponse<AdminQuestResponse> getQuests(
            @ParameterObject
            @SortDefault(sort = {"id"}, direction = Sort.Direction.ASC)
            Pageable pageable,
            @Parameter(description = "활성 여부 필터. 생략하면 활성 여부 조건 없이 조회합니다.")
            @RequestParam(name = "isActive", required = false) Boolean isActive
    );

    @Operation(summary = "퀘스트 비활성화",
            description = "퀘스트ID로 퀘스트를 비활성화 처리합니다."
    )
    @ApiResponse(responseCode = "204", description = "퀘스트 비활성화 성공")
    @ApiResponse(responseCode = "401", description = "인증되지 않은 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자 권한 부족 또는 정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "다른 요청에서 퀘스트가 먼저 변경됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "퀘스트를 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    void deactivate(
            @PathVariable Long questId
    );

    @Operation(summary = "퀘스트 정보 수정",
            description = "퀘스트ID로 퀘스트 제목과 설명을 수정합니다."
    )
    @ApiResponse(responseCode = "200", description = "퀘스트 수정 성공")
    @ApiResponse(responseCode = "400", description = "요청 데이터 검증 실패",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증되지 않은 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자 권한 부족 또는 정지된 회원",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "다른 요청에서 퀘스트가 먼저 변경됨",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "퀘스트를 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    AdminQuestResponse put(
            @PathVariable Long questId,
            @Valid @RequestBody PutQuestRequest req
    );
}
