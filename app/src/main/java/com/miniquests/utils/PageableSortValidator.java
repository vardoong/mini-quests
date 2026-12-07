package com.miniquests.utils;

import com.miniquests.common.error.BusinessException;
import com.miniquests.error.AppErrorCode;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PageableSortValidator {

    private PageableSortValidator() {
    }

    public static void rejectSort(Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            throw new BusinessException(
                    AppErrorCode.INVALID_REQUEST,
                    Map.of(
                            "fieldErrors",
                            List.of(Map.of(
                                    "field", "sort",
                                    "message", "정렬을 지원하지 않습니다."
                            ))
                    )
            );
        }
    }

    public static void validate(Pageable pageable, Set<String> allowedSortProperties) {
        boolean hasUnsupportedSort = pageable.getSort().stream()
                .map(Sort.Order::getProperty)
                .anyMatch(property -> !allowedSortProperties.contains(property));

        if (hasUnsupportedSort) {
            throw new BusinessException(
                    AppErrorCode.INVALID_REQUEST,
                    Map.of(
                            "fieldErrors",
                            List.of(Map.of(
                                    "field", "sort",
                                    "message", "허용되지 않는 정렬 기준입니다."
                            ))
                    )
            );
        }
    }
}
