package com.miniquests.quest.application;

import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestQueryServiceTest {

    @Mock
    private QuestRepository questRepository;

    @Mock
    private UserQuestRepository userQuestRepository;

    @InjectMocks
    private QuestQueryService questQueryService;

    @Test
    @DisplayName("활성 퀘스트 목록을 페이지 정보와 함께 반환한다")
    void findsActiveQuestsWithPageable() {
        Quest quest = Quest.builder()
                .title("활성 퀘스트")
                .description("조회 가능한 퀘스트")
                .build();
        quest.active();

        List<Quest> expected = List.of(quest);
        var requestedPageable = PageRequest.of(
                0,
                20,
                Sort.by(Sort.Direction.DESC, "title")
        );
        var fixedPageable = PageRequest.of(0, 20);
        Page<Quest> expectedPage = new PageImpl<>(expected, fixedPageable, expected.size());
        when(questRepository.findByIsActiveTrueOrderByIdAsc(fixedPageable)).thenReturn(expectedPage);

        assertEquals(expectedPage, questQueryService.findActiveQuests(requestedPageable));
        verify(questRepository).findByIsActiveTrueOrderByIdAsc(fixedPageable);
    }

    @Test
    @DisplayName("상태 필터 없이 전체 퀘스트 조회를 페이지 정보와 함께 위임한다")
    void findsAllQuestsWithoutStatusFilter() {
        Quest activeQuest = Quest.builder()
                .title("첫 번째 퀘스트")
                .description("활성")
                .build();
        activeQuest.active();
        Quest inactiveQuest = Quest.builder()
                .title("두 번째 퀘스트")
                .description("비활성")
                .build();
        List<Quest> expected = List.of(activeQuest, inactiveQuest);
        var requestedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "title"));
        var stablePageable = PageRequest.of(
                0,
                20,
                Sort.by(Sort.Direction.DESC, "title")
                        .and(Sort.by(Sort.Direction.ASC, "id"))
        );
        Page<Quest> expectedPage = new PageImpl<>(expected, stablePageable, expected.size());
        when(questRepository.findAll(stablePageable)).thenReturn(expectedPage);

        assertEquals(expectedPage, questQueryService.getAllQuests(null, requestedPageable));
        verify(questRepository).findAll(stablePageable);
    }

    @Test
    @DisplayName("활성 상태 필터를 적용해 퀘스트를 조회한다")
    void findsQuestsByActiveStatus() {
        Quest activeQuest = Quest.builder()
                .title("활성 퀘스트")
                .description("관리자 필터 테스트")
                .build();
        activeQuest.active();
        var pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<Quest> expectedPage = new PageImpl<>(List.of(activeQuest), pageable, 1);
        when(questRepository.findAllByIsActive(true, pageable)).thenReturn(expectedPage);

        assertEquals(expectedPage, questQueryService.getAllQuests(true, pageable));
        verify(questRepository).findAllByIsActive(true, pageable);
    }

    @Test
    @DisplayName("비활성 상태 필터를 적용해 퀘스트를 조회한다")
    void findsInactiveQuests() {
        Quest inactiveQuest = Quest.builder()
                .title("비활성 퀘스트")
                .description("관리자 필터 테스트")
                .build();
        var pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<Quest> expectedPage = new PageImpl<>(List.of(inactiveQuest), pageable, 1);
        when(questRepository.findAllByIsActive(false, pageable)).thenReturn(expectedPage);

        assertEquals(expectedPage, questQueryService.getAllQuests(false, pageable));
        verify(questRepository).findAllByIsActive(false, pageable);
    }

    @Test
    @DisplayName("활성 퀘스트 상세 정보를 반환한다")
    void findsActiveQuest() {
        Quest quest = Quest.builder()
                .title("활성 퀘스트")
                .description("조회 가능한 퀘스트")
                .build();
        quest.active();

        when(questRepository.findByIdAndIsActiveTrue(1L))
                .thenReturn(Optional.of(quest));

        assertEquals(Optional.of(quest), questQueryService.findActiveQuest(1L));
        verify(questRepository).findByIdAndIsActiveTrue(1L);
    }

    @Test
    @DisplayName("활성 퀘스트가 없으면 빈 결과를 반환한다")
    void returnsEmptyWhenActiveQuestDoesNotExist() {
        when(questRepository.findByIdAndIsActiveTrue(1L))
                .thenReturn(Optional.empty());

        assertEquals(Optional.empty(), questQueryService.findActiveQuest(1L));
    }

    @Test
    @DisplayName("회원의 퀘스트 진행 목록을 고정 정렬과 페이지 정보로 반환한다")
    void findsMyQuests() {
        Long userId = 10L;
        Quest quest = Quest.builder()
                .title("내 퀘스트")
                .description("진행 중인 퀘스트")
                .build();
        UserQuest userQuest = UserQuest.builder()
                .userId(userId)
                .quest(quest)
                .build();
        Pageable requestedPageable = PageRequest.of(1, 10);
        Pageable stablePageable = PageRequest.of(
                1,
                10,
                Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id"))
        );
        Page<UserQuest> expected = new PageImpl<>(List.of(userQuest), stablePageable, 11);
        when(userQuestRepository.findAllByUserId(userId, stablePageable))
                .thenReturn(expected);

        assertEquals(expected, questQueryService.findMyQuests(userId, requestedPageable));
        verify(userQuestRepository).findAllByUserId(userId, stablePageable);
    }

    @Test
    @DisplayName("회원의 퀘스트 진행 정보가 없으면 빈 페이지를 반환한다")
    void returnsEmptyWhenMemberHasNoQuests() {
        Long userId = 10L;
        Pageable requestedPageable = PageRequest.of(0, 20);
        Pageable stablePageable = PageRequest.of(
                0,
                20,
                Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id"))
        );
        Page<UserQuest> emptyPage = Page.empty(stablePageable);
        when(userQuestRepository.findAllByUserId(userId, stablePageable))
                .thenReturn(emptyPage);

        assertEquals(emptyPage, questQueryService.findMyQuests(userId, requestedPageable));
        verify(userQuestRepository).findAllByUserId(userId, stablePageable);
    }
}
