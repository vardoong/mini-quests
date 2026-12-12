package com.miniquests.quest.application;

import com.miniquests.common.error.BusinessException;
import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.domain.UserQuestStatus;
import com.miniquests.quest.error.QuestErrorCode;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestCommandServiceTest {

    @Mock
    private QuestRepository questRepository;

    @Mock
    private UserQuestRepository userQuestRepository;

    @InjectMocks
    private QuestCommandService questCommandService;

    @Test
    @DisplayName("퀘스트를 생성하면 비활성 상태로 저장하고 반환한다")
    void createsInactiveQuest() {
        String title = "새 퀘스트";
        String description = "관리자가 등록한 퀘스트";
        when(questRepository.save(any(Quest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Quest createdQuest = questCommandService.create(title, description);

        ArgumentCaptor<Quest> questCaptor = ArgumentCaptor.forClass(Quest.class);
        verify(questRepository).save(questCaptor.capture());

        Quest savedQuest = questCaptor.getValue();
        assertSame(savedQuest, createdQuest);
        assertEquals(title, savedQuest.getTitle());
        assertEquals(description, savedQuest.getDescription());
        assertFalse(savedQuest.getIsActive());
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("비활성 퀘스트를 활성화한다")
    void activatesQuest() {
        Long questId = 20L;
        Quest quest = Quest.builder()
                .title("활성화 대상 퀘스트")
                .description("관리자 활성화 테스트")
                .build();
        when(questRepository.findById(questId)).thenReturn(Optional.of(quest));

        questCommandService.activate(questId);

        assertTrue(quest.getIsActive());
        verify(questRepository).findById(questId);
        verify(questRepository).save(quest);
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트는 활성화할 수 없다")
    void doesNotActivateQuestWhenItDoesNotExist() {
        Long questId = 20L;
        when(questRepository.findById(questId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.activate(questId)
        );

        assertEquals(QuestErrorCode.QUEST_NOT_FOUND, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());
        verify(questRepository, never()).save(any(Quest.class));
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("활성 퀘스트를 비활성화한다")
    void deactivatesQuest() {
        Long questId = 20L;
        Quest quest = activeQuest();
        when(questRepository.findById(questId)).thenReturn(Optional.of(quest));

        questCommandService.deactivate(questId);

        assertFalse(quest.getIsActive());
        verify(questRepository).findById(questId);
        verify(questRepository).save(quest);
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트는 비활성화할 수 없다")
    void doesNotDeactivateQuestWhenItDoesNotExist() {
        Long questId = 20L;
        when(questRepository.findById(questId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.deactivate(questId)
        );

        assertEquals(QuestErrorCode.QUEST_NOT_FOUND, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());
        verify(questRepository, never()).save(any(Quest.class));
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("퀘스트 제목과 설명을 수정하고 활성 상태는 유지한다")
    void updatesQuestDetailsAndPreservesActiveStatus() {
        Long questId = 20L;
        String title = "수정된 퀘스트";
        String description = "수정된 설명";
        Quest quest = activeQuest();
        when(questRepository.findById(questId)).thenReturn(Optional.of(quest));
        when(questRepository.save(any(Quest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Quest updatedQuest = questCommandService.put(questId, title, description);

        assertSame(quest, updatedQuest);
        assertEquals(title, updatedQuest.getTitle());
        assertEquals(description, updatedQuest.getDescription());
        assertTrue(updatedQuest.getIsActive());
        verify(questRepository).findById(questId);
        verify(questRepository).save(quest);
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트는 수정할 수 없다")
    void doesNotUpdateQuestWhenItDoesNotExist() {
        Long questId = 20L;
        when(questRepository.findById(questId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.put(questId, "수정된 퀘스트", "수정된 설명")
        );

        assertEquals(QuestErrorCode.QUEST_NOT_FOUND, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());
        verify(questRepository, never()).save(any(Quest.class));
        verifyNoInteractions(userQuestRepository);
    }

    @Test
    @DisplayName("다른 요청이 먼저 퀘스트를 수정하면 충돌 오류를 반환한다")
    void mapsOptimisticLockFailureWhenUpdatingQuest() {
        Long questId = 20L;
        Quest quest = activeQuest();
        when(questRepository.findById(questId)).thenReturn(Optional.of(quest));
        when(questRepository.save(any(Quest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new ObjectOptimisticLockingFailureException(Quest.class, questId))
                .when(questRepository).flush();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.put(questId, "변경된 퀘스트", "변경된 설명")
        );

        assertEquals(QuestErrorCode.QUEST_MODIFIED_CONCURRENTLY, exception.getErrorCode());
    }

    @Test
    @DisplayName("활성 퀘스트를 처음 시작하면 진행 정보를 저장한다")
    void startsActiveQuest() {
        Long userId = 10L;
        Long questId = 20L;
        when(userQuestRepository.insertIfActiveAndNotAlreadyStarted(userId, questId))
                .thenReturn(1);

        questCommandService.start(userId, questId);

        verify(userQuestRepository).insertIfActiveAndNotAlreadyStarted(userId, questId);
        verify(userQuestRepository, never()).existsByUserIdAndQuest_Id(userId, questId);
    }

    @Test
    @DisplayName("활성 퀘스트가 없으면 시작할 수 없다")
    void doesNotStartWhenActiveQuestDoesNotExist() {
        Long userId = 10L;
        Long questId = 20L;
        when(userQuestRepository.insertIfActiveAndNotAlreadyStarted(userId, questId))
                .thenReturn(0);
        when(userQuestRepository.existsByUserIdAndQuest_Id(userId, questId))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.start(userId, questId)
        );
        assertEquals(QuestErrorCode.ACTIVE_QUEST_NOT_FOUND, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());

        verify(userQuestRepository).insertIfActiveAndNotAlreadyStarted(userId, questId);
        verify(userQuestRepository).existsByUserIdAndQuest_Id(userId, questId);
    }

    @Test
    @DisplayName("이미 시작한 퀘스트는 다시 시작할 수 없다")
    void doesNotStartAlreadyStartedQuest() {
        Long userId = 10L;
        Long questId = 20L;
        when(userQuestRepository.insertIfActiveAndNotAlreadyStarted(userId, questId))
                .thenReturn(0);
        when(userQuestRepository.existsByUserIdAndQuest_Id(userId, questId))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.start(userId, questId)
        );
        assertEquals(QuestErrorCode.QUEST_ALREADY_STARTED, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());

        verify(userQuestRepository).insertIfActiveAndNotAlreadyStarted(userId, questId);
        verify(userQuestRepository).existsByUserIdAndQuest_Id(userId, questId);
    }

    @Test
    @DisplayName("진행 중인 퀘스트를 완료하고 완료 시각을 기록한다")
    void completesUserQuest() {
        Long userId = 10L;
        Long questId = 20L;
        Instant completedAt = Instant.parse("2026-11-26T10:00:00Z");
        UserQuest userQuest = userQuest(userId, activeQuest());
        when(userQuestRepository.findByUserIdAndQuest_Id(userId, questId))
                .thenReturn(Optional.of(userQuest));

        questCommandService.complete(userId, questId, completedAt);

        assertEquals(UserQuestStatus.COMPLETED, userQuest.getStatus());
        assertEquals(completedAt, userQuest.getCompletedAt());
        verify(userQuestRepository).flush();
    }

    @Test
    @DisplayName("사용자의 퀘스트 진행 정보가 없으면 완료할 수 없다")
    void doesNotCompleteWhenUserQuestDoesNotExist() {
        Long userId = 10L;
        Long questId = 20L;
        Instant completedAt = Instant.parse("2026-11-26T10:00:00Z");
        when(userQuestRepository.findByUserIdAndQuest_Id(userId, questId))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.complete(userId, questId, completedAt)
        );
        assertEquals(QuestErrorCode.USER_QUEST_NOT_FOUND, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());
        verify(userQuestRepository, never()).flush();
    }

    @Test
    @DisplayName("이미 완료된 퀘스트는 다시 완료할 수 없다")
    void doesNotCompleteAlreadyCompletedQuest() {
        Long userId = 10L;
        Long questId = 20L;
        Instant firstCompletedAt = Instant.parse("2026-11-25T10:00:00Z");
        Instant secondCompletedAt = Instant.parse("2026-11-26T10:00:00Z");
        UserQuest userQuest = userQuest(userId, activeQuest());
        userQuest.complete(firstCompletedAt);

        when(userQuestRepository.findByUserIdAndQuest_Id(userId, questId))
                .thenReturn(Optional.of(userQuest));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.complete(userId, questId, secondCompletedAt)
        );
        assertEquals(QuestErrorCode.QUEST_ALREADY_COMPLETED, exception.getErrorCode());
        assertEquals(Map.of(), exception.getDetails());

        assertEquals(UserQuestStatus.COMPLETED, userQuest.getStatus());
        assertEquals(firstCompletedAt, userQuest.getCompletedAt());
        verify(userQuestRepository, never()).flush();
    }

    @Test
    @DisplayName("완료 시점에 낙관적 잠금 충돌이 나면 이미 완료된 퀘스트 오류를 반환한다")
    void mapsOptimisticLockFailureToAlreadyCompleted() {
        Long userId = 10L;
        Long questId = 20L;
        Instant completedAt = Instant.parse("2026-11-26T10:00:00Z");
        UserQuest userQuest = userQuest(userId, activeQuest());
        when(userQuestRepository.findByUserIdAndQuest_Id(userId, questId))
                .thenReturn(Optional.of(userQuest));
        doThrow(new ObjectOptimisticLockingFailureException(UserQuest.class, 1L))
                .when(userQuestRepository).flush();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> questCommandService.complete(userId, questId, completedAt)
        );

        assertEquals(QuestErrorCode.QUEST_ALREADY_COMPLETED, exception.getErrorCode());
    }

    private UserQuest userQuest(Long userId, Quest quest) {
        return UserQuest.builder()
                .userId(userId)
                .quest(quest)
                .build();
    }

    private Quest activeQuest() {
        Quest quest = Quest.builder()
                .title("테스트 퀘스트")
                .description("시작 서비스 테스트")
                .build();
        quest.active();
        return quest;
    }
}
