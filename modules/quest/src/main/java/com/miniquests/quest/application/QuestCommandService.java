package com.miniquests.quest.application;

import com.miniquests.common.error.BusinessException;
import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.error.QuestErrorCode;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class QuestCommandService {

    private final QuestRepository questRepository;
    private final UserQuestRepository userQuestRepository;

    @Transactional
    public void start(Long userId, Long questId) {
        int insertedRows = userQuestRepository.insertIfActiveAndNotAlreadyStarted(userId, questId);
        if (insertedRows == 0) {
            if (!userQuestRepository.existsByUserIdAndQuest_Id(userId, questId)) {
                throw new BusinessException(QuestErrorCode.ACTIVE_QUEST_NOT_FOUND);
            }
            throw new BusinessException(QuestErrorCode.QUEST_ALREADY_STARTED);
        }
    }

    @Transactional
    public void complete(Long userId, Long questId, Instant completedAt) {
        UserQuest userQuest = userQuestRepository.findByUserIdAndQuest_Id(userId, questId)
                .orElseThrow(() -> new BusinessException(QuestErrorCode.USER_QUEST_NOT_FOUND));
        userQuest.complete(Objects.requireNonNull(completedAt));

        try {
            userQuestRepository.flush();
        } catch (OptimisticLockingFailureException exception) {
            throw new BusinessException(QuestErrorCode.QUEST_ALREADY_COMPLETED);
        }
    }

    @Transactional
    public Quest create(String title, String description) {
        Quest quest = Quest.builder()
                .title(title)
                .description(description)
                .build();

        return questRepository.save(quest);
    }

    @Transactional
    public void activate(Long questId) {
        Optional<Quest> optionalQuest = questRepository.findById(questId);
        if (optionalQuest.isEmpty()) {
            throw new BusinessException(QuestErrorCode.QUEST_NOT_FOUND);
        }

        Quest quest = optionalQuest.get();
        quest.active();
        questRepository.save(quest);
        flushQuestChanges();
    }

    @Transactional
    public void deactivate(Long questId) {
        Optional<Quest> optionalQuest = questRepository.findById(questId);
        if (optionalQuest.isEmpty()) {
            throw new BusinessException(QuestErrorCode.QUEST_NOT_FOUND);
        }

        Quest quest = optionalQuest.get();
        quest.deactivate();
        questRepository.save(quest);
        flushQuestChanges();
    }

    @Transactional
    public Quest put(Long questId, String title, String description) {
        Optional<Quest> optionalQuest = questRepository.findById(questId);
        if (optionalQuest.isEmpty()) {
            throw new BusinessException(QuestErrorCode.QUEST_NOT_FOUND);
        }

        Quest quest = optionalQuest.get();
        quest.update(title, description);
        Quest updatedQuest = questRepository.save(quest);
        flushQuestChanges();
        return updatedQuest;
    }

    private void flushQuestChanges() {
        try {
            questRepository.flush();
        } catch (OptimisticLockingFailureException exception) {
            throw new BusinessException(QuestErrorCode.QUEST_MODIFIED_CONCURRENTLY);
        }
    }
}
