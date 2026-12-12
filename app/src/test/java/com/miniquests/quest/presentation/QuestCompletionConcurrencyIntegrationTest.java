package com.miniquests.quest.presentation;

import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.domain.UserQuestStatus;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.repository.UserQuestRepository;
import com.miniquests.user.domain.User;
import com.miniquests.user.domain.UserStatus;
import com.miniquests.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
class QuestCompletionConcurrencyIntegrationTest {

    private static final String OIDC_ISSUER = "http://127.0.0.1:8080/realms/mini-quests";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuestRepository questRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserQuestRepository userQuestRepository;

    private Long testUserId;

    @AfterEach
    void cleanQuestData() {
        userQuestRepository.deleteAllInBatch();
        questRepository.deleteAllInBatch();
        if (testUserId != null) {
            userRepository.deleteById(testUserId);
        }
    }

    @Test
    @DisplayName("같은 퀘스트 동시 완료 요청은 한 번만 성공하고 나머지는 이미 완료한 오류를 반환한다")
    void allowsOnlyOneConcurrentQuestCompletion() throws Exception {
        String subject = UUID.randomUUID().toString();
        User user = userRepository.saveAndFlush(User.builder()
                .displayName("동시 완료 테스트 회원")
                .oidcIssuer(OIDC_ISSUER)
                .oidcSubject(subject)
                .status(UserStatus.ACTIVE)
                .build());
        testUserId = user.getId();

        Quest quest = Quest.builder()
                .title("동시 완료 테스트 퀘스트")
                .description("중복 완료 요청 검증")
                .build();
        quest.active();
        quest = questRepository.saveAndFlush(quest);
        userQuestRepository.saveAndFlush(UserQuest.builder()
                .userId(user.getId())
                .quest(quest)
                .build());

        long questId = quest.getId();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        Callable<Response> request = () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("동시 요청 시작 신호를 받지 못했습니다.");
            }

            MvcResult result = mockMvc.perform(post("/api/quests/{questId}/complete", questId)
                            .with(authenticatedJwt(subject)))
                    .andReturn();
            return new Response(
                    result.getResponse().getStatus(),
                    result.getResponse().getContentAsString()
            );
        };

        try {
            Future<Response> firstRequest = executor.submit(request);
            Future<Response> secondRequest = executor.submit(request);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            List<Response> responses = List.of(
                    firstRequest.get(10, TimeUnit.SECONDS),
                    secondRequest.get(10, TimeUnit.SECONDS)
            );

            assertEquals(1, responses.stream()
                    .filter(response -> response.status() == HttpStatus.NO_CONTENT.value())
                    .count());

            Response conflict = responses.stream()
                    .filter(response -> response.status() == HttpStatus.CONFLICT.value())
                    .findFirst()
                    .orElseThrow();
            assertTrue(conflict.body().contains("\"code\":\"QUE-004\""));

            UserQuest completedUserQuest = userQuestRepository
                    .findByUserIdAndQuest_Id(user.getId(), questId)
                    .orElseThrow();
            assertEquals(UserQuestStatus.COMPLETED, completedUserQuest.getStatus());
            assertNotNull(completedUserQuest.getCompletedAt());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private RequestPostProcessor authenticatedJwt(String subject) {
        return jwt().jwt(token -> token
                .claim("iss", OIDC_ISSUER)
                .subject(subject)
                .claim("name", "동시 완료 테스트 회원"));
    }

    private record Response(int status, String body) {
    }
}
