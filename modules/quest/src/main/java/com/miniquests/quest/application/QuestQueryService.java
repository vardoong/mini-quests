package com.miniquests.quest.application;

import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestQueryService {

    private final QuestRepository questRepository;
    private final UserQuestRepository userQuestRepository;

    public Page<Quest> findActiveQuests(Pageable pageable) {
        Pageable paging = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );
        return questRepository.findByIsActiveTrueOrderByIdAsc(paging);
    }

    public Optional<Quest> findActiveQuest(Long questId) {
        return questRepository.findByIdAndIsActiveTrue(questId);
    }

    public Page<UserQuest> findMyQuests(Long userId, Pageable pageable) {
        Sort stableSort = Sort.by(
                Sort.Order.desc("startedAt"),
                Sort.Order.desc("id")
        );
        Pageable stablePageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                stableSort
        );
        return userQuestRepository.findAllByUserId(userId, stablePageable);
    }

    public Page<Quest> getAllQuests(Boolean isActive, Pageable pageable) {
        Pageable stablePageable = withIdTieBreaker(pageable);

        if (isActive == null) {
            return questRepository.findAll(stablePageable);
        }
        return questRepository.findAllByIsActive(isActive, stablePageable);
    }

    private Pageable withIdTieBreaker(Pageable pageable) {
        Sort sort = pageable.getSort();
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

}
