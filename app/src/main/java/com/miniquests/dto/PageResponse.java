package com.miniquests.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        @Schema(description = "현재 페이지의 응답 데이터")
        List<T> content,

        @Schema(description = "페이지 정보")
        PageInfo page
) {
    public record PageInfo(
            @Schema(description = "현재 페이지 번호. 0부터 시작합니다.",
                    example = "0")
            int number,

            @Schema(description = "요청에 적용된 페이지 크기",
                    example = "20")
            int size,

            @Schema(description = "전체 검색 결과 수",
                    example = "47")
            long totalElements,

            @Schema(description = "전체 페이지 수",
                    example = "3")
            int totalPages,

            @Schema(description = "다음 페이지 존재 여부",
                    example = "true")
            boolean hasNext
    ) {
        public static PageInfo from(Page<?> p) {
            return new PageInfo(
                    p.getNumber(),
                    p.getSize(),
                    p.getTotalElements(),
                    p.getTotalPages(),
                    p.hasNext()
            );
        }
    }
}
