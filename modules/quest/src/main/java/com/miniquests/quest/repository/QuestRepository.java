package com.miniquests.quest.repository;

import com.miniquests.quest.domain.Quest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestRepository extends JpaRepository<Quest, Long> {

    Page<Quest> findByIsActiveTrueOrderByIdAsc(Pageable pageable);

    Optional<Quest> findByIdAndIsActiveTrue(Long id);

    Page<Quest> findAllByIsActive(Boolean isActive, Pageable pageable);
}
