package com.miniquests.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record ErrorResponse(
        @Schema(description = "애플리케이션 오류 코드",
                example = "APP-003")
        String code,

        @Schema(description = "사용자에게 표시할 오류 메시지",
                example = "요청 값이 유효하지 않습니다.")
        String message,

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        @Schema(description = "오류 상세 정보. 없으면 응답에서 생략됩니다.")
        Map<String, Object> details
) {
    public ErrorResponse(String code, String message) {
        this(code, message, null);
    }
}
