package com.miniquests.quest.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateQuestRequest(
        @NotBlank
        @Size(max = 50)
        String title,
        String description
) {
}
