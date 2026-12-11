package com.miniquests.quest.presentation;

import com.miniquests.common.error.BusinessException;
import com.miniquests.dto.PageResponse;
import com.miniquests.quest.application.QuestCommandService;
import com.miniquests.quest.application.QuestQueryService;
import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.error.QuestErrorCode;
import com.miniquests.quest.presentation.dto.MyQuestResponse;
import com.miniquests.quest.presentation.dto.QuestResponse;
import com.miniquests.security.JwtUserResolver;
import com.miniquests.user.domain.User;
import com.miniquests.utils.PageableSortValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/quests")
@RequiredArgsConstructor
public class QuestController implements QuestApi {

    private final QuestQueryService questQueryService;
    private final QuestCommandService questCommandService;
    private final JwtUserResolver jwtUserResolver;

    @GetMapping
    public PageResponse<QuestResponse> findActiveQuests(
            Pageable pageable
    ) {
        PageableSortValidator.rejectSort(pageable);

        Page<Quest> items = questQueryService.findActiveQuests(pageable);
        return new PageResponse<>(
                items.getContent().stream().map(QuestResponse::from).toList(),
                PageResponse.PageInfo.from(items)
        );
    }

    @GetMapping("/{questId}")
    public QuestResponse findActiveQuest(@PathVariable Long questId) {
        return questQueryService.findActiveQuest(questId)
                .map(QuestResponse::from)
                .orElseThrow(() ->
                        new BusinessException(QuestErrorCode.ACTIVE_QUEST_NOT_FOUND)
                );
    }

    @PostMapping("/{questId}/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void startQuest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long questId
    ) {
        User user = jwtUserResolver.resolve(jwt);
        questCommandService.start(user.getId(), questId);
    }

    @PostMapping("/{questId}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeQuest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long questId
    ) {
        User user = jwtUserResolver.resolve(jwt);
        questCommandService.complete(user.getId(), questId, Instant.now());
    }

    @GetMapping("/my")
    public PageResponse<MyQuestResponse> findMyQuests(
            @AuthenticationPrincipal Jwt jwt,
            Pageable pageable
    ) {
        PageableSortValidator.rejectSort(pageable);

        User user = jwtUserResolver.resolve(jwt);
        Page<UserQuest> items = questQueryService.findMyQuests(user.getId(), pageable);
        return new PageResponse<>(
                items.getContent().stream()
                        .map(MyQuestResponse::from)
                        .toList(),
                PageResponse.PageInfo.from(items)
        );
    }
}
