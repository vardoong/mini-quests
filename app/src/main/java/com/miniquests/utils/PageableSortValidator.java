package com.miniquests.utils;

import com.miniquests.common.error.BusinessException;
import com.miniquests.error.AppErrorCode;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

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
}
