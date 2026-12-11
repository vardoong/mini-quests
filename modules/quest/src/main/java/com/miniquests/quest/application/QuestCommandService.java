package com.miniquests.quest.application;

import com.miniquests.common.error.BusinessException;
import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuestStatus;
import com.miniquests.quest.error.QuestErrorCode;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import lombok.RequiredArgsConstructor;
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
        Optional<Quest> optionalQuest = questRepository.findByIdAndIsActiveTrue(questId);
        if (optionalQuest.isEmpty()) {
            throw new BusinessException(QuestErrorCode.ACTIVE_QUEST_NOT_FOUND);
        }

        int insertedRows = userQuestRepository.insertIfNotAlreadyStarted(userId, questId);
        if (insertedRows == 0) {
            throw new BusinessException(QuestErrorCode.QUEST_ALREADY_STARTED);
        }
    }

    @Transactional
    public void complete(Long userId, Long questId, Instant completedAt) {
        Objects.requireNonNull(completedAt);

        int updatedRows = userQuestRepository.completeIfInProgress(
                userId,
                questId,
                completedAt,
                UserQuestStatus.IN_PROGRESS,
                UserQuestStatus.COMPLETED
        );
        if (updatedRows == 1) {
            return;
        }

        if (userQuestRepository.findByUserIdAndQuest_Id(userId, questId).isEmpty()) {
            throw new BusinessException(QuestErrorCode.USER_QUEST_NOT_FOUND);
        }
        throw new BusinessException(QuestErrorCode.QUEST_ALREADY_COMPLETED);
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
    }

    @Transactional
    public Quest put(Long questId, String title, String description) {
        Optional<Quest> optionalQuest = questRepository.findById(questId);
        if (optionalQuest.isEmpty()) {
            throw new BusinessException(QuestErrorCode.QUEST_NOT_FOUND);
        }

        Quest quest = optionalQuest.get();
        quest.update(title, description);
        return questRepository.save(quest);
    }
}
