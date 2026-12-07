package com.miniquests.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        List<T> content,
        PageInfo page
) {
    public record PageInfo(
            int number,
            int size,
            long totalElements,
            int totalPages,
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
