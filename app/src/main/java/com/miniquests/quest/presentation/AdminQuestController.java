package com.miniquests.quest.presentation;

import com.miniquests.dto.PageResponse;
import com.miniquests.quest.application.QuestCommandService;
import com.miniquests.quest.application.QuestQueryService;
import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.presentation.dto.AdminQuestResponse;
import com.miniquests.quest.presentation.dto.CreateQuestRequest;
import com.miniquests.quest.presentation.dto.PutQuestRequest;
import com.miniquests.utils.PageableSortValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/admin/quests")
@RequiredArgsConstructor
public class AdminQuestController implements AdminQuestApi {

    private static final Set<String> ALLOWED_SORT_PROPERTIES =
            Set.of("id", "title", "isActive");
    private final QuestCommandService questCommandService;
    private final QuestQueryService questQueryService;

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

    @GetMapping
    public PageResponse<AdminQuestResponse> getQuests(
            @SortDefault(
                    sort = {"id"},
                    direction = Sort.Direction.ASC
            ) Pageable pageable,
            @RequestParam(name = "isActive", required = false) Boolean isActive
    ) {
        PageableSortValidator.validate(pageable, ALLOWED_SORT_PROPERTIES);

        Page<Quest> items = questQueryService.getAllQuests(isActive, pageable);
        return new PageResponse<>(
                items.getContent().stream().map(AdminQuestResponse::from).toList(),
                PageResponse.PageInfo.from(items)
        );
    }

    @PatchMapping("/{questId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(
            @PathVariable Long questId
    ) {
        questCommandService.deactivate(questId);
    }

    @PutMapping("/{questId}")
    public AdminQuestResponse put(
            @PathVariable Long questId,
            @Valid @RequestBody PutQuestRequest req
    ) {
        return AdminQuestResponse.from(questCommandService.put(questId, req.title(), req.description()));
    }
}
