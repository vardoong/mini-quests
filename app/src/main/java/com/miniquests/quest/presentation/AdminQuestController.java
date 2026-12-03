package com.miniquests.quest.presentation;

import com.miniquests.quest.application.QuestCommandService;
import com.miniquests.quest.presentation.dto.AdminQuestResponse;
import com.miniquests.quest.presentation.dto.CreateQuestRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/quests")
@RequiredArgsConstructor
public class AdminQuestController {

    private final QuestCommandService questCommandService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminQuestResponse create(
            @Valid @RequestBody CreateQuestRequest req
    ) {

        return AdminQuestResponse.from(
                questCommandService.create(req.title(), req.description())
        );
    }

    @PatchMapping("/{questId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(
            @PathVariable Long questId
    ) {
        questCommandService.activate(questId);
    }
}
