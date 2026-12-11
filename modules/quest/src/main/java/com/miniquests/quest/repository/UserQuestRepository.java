package com.miniquests.quest.repository;

import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.domain.UserQuestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface UserQuestRepository extends JpaRepository<UserQuest, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO public.user_quests (user_id, quest_id)
            VALUES (:userId, :questId)
            ON CONFLICT ON CONSTRAINT uq_user_quests_user_quest DO NOTHING
            """, nativeQuery = true)
    int insertIfNotAlreadyStarted(
            @Param("userId") Long userId,
            @Param("questId") Long questId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserQuest userQuest
            SET userQuest.status = :completedStatus,
                userQuest.completedAt = :completedAt
            WHERE userQuest.userId = :userId
              AND userQuest.quest.id = :questId
              AND userQuest.status = :inProgressStatus
            """)
    int completeIfInProgress(
            @Param("userId") Long userId,
            @Param("questId") Long questId,
            @Param("completedAt") Instant completedAt,
            @Param("inProgressStatus") UserQuestStatus inProgressStatus,
            @Param("completedStatus") UserQuestStatus completedStatus
    );

    Optional<UserQuest> findByUserIdAndQuest_Id(Long userId, Long questId);

    @EntityGraph(attributePaths = "quest")
    Page<UserQuest> findAllByUserId(Long userId, Pageable pageable);
}
