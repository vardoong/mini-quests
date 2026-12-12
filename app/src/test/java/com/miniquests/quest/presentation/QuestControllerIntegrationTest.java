package com.miniquests.quest.presentation;

import com.miniquests.quest.domain.Quest;
import com.miniquests.quest.repository.QuestRepository;
import com.miniquests.quest.domain.UserQuest;
import com.miniquests.quest.domain.UserQuestStatus;
import com.miniquests.quest.repository.UserQuestRepository;
import com.miniquests.user.domain.User;
import com.miniquests.user.domain.UserStatus;
import com.miniquests.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuestControllerIntegrationTest {

    private static final String OIDC_ISSUER = "http://127.0.0.1:8080/realms/mini-quests";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuestRepository questRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserQuestRepository userQuestRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanQuestData() {
        userQuestRepository.deleteAllInBatch();
        questRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("인증되지 않은 요청은 공통 인증 오류 응답을 반환한다")
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/quests"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("APP-002"))
                .andExpect(jsonPath("$.message").value("인증이 필요합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("subject 클레임이 없는 인증 토큰은 퀘스트 API 접근을 거부한다")
    void rejectsAuthenticatedJwtWithoutSubjectClaim() throws Exception {
        mockMvc.perform(get("/api/quests")
                        .with(jwt().jwt(token -> token
                                .claim("iss", OIDC_ISSUER)
                                .claims(claims -> claims.remove("sub")))))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.code").value("APP-001"))
                .andExpect(jsonPath("$.message")
                        .value("인증 토큰에 필수 사용자 정보가 없습니다."));
    }

    @Test
    @DisplayName("공백 subject 클레임이 있는 인증 토큰은 퀘스트 API 접근을 거부한다")
    void rejectsAuthenticatedJwtWithBlankSubjectClaim() throws Exception {
        mockMvc.perform(get("/api/quests")
                        .with(jwt().jwt(token -> token
                                .claim("iss", OIDC_ISSUER)
                                .subject("   "))))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.code").value("APP-001"))
                .andExpect(jsonPath("$.message")
                        .value("인증 토큰에 필수 사용자 정보가 없습니다."));
    }

    @Test
    @DisplayName("iss 클레임이 없는 인증 토큰은 퀘스트 API 접근을 거부한다")
    void rejectsAuthenticatedJwtWithoutIssuerClaim() throws Exception {
        mockMvc.perform(get("/api/quests")
                        .with(jwt().jwt(token -> token.subject(UUID.randomUUID().toString()))))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.code").value("APP-001"))
                .andExpect(jsonPath("$.message")
                        .value("인증 토큰에 필수 사용자 정보가 없습니다."));
    }

    @Test
    @DisplayName("subject 클레임이 없는 관리자 토큰은 관리자 API 접근을 거부한다")
    void rejectsAdminJwtWithoutSubjectClaim() throws Exception {
        mockMvc.perform(get("/api/admin/quests")
                        .with(jwt()
                                .jwt(token -> token
                                        .claim("iss", OIDC_ISSUER)
                                        .claims(claims -> claims.remove("sub")))
                                .authorities(new SimpleGrantedAuthority("ROLE_QUEST_ADMIN"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("APP-001"))
                .andExpect(jsonPath("$.message")
                        .value("인증 토큰에 필수 사용자 정보가 없습니다."));
    }

    @Test
    @DisplayName("활성 회원은 퀘스트 API에 접근할 수 있다")
    void allowsActiveUserToAccessQuestApi() throws Exception {
        String subject = UUID.randomUUID().toString();
        userRepository.saveAndFlush(User.builder()
                .displayName("활성 회원")
                .oidcIssuer(OIDC_ISSUER)
                .oidcSubject(subject)
                .status(UserStatus.ACTIVE)
                .build());

        mockMvc.perform(get("/api/quests")
                        .with(authenticatedJwt(subject, "활성 회원", "active@example.com")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("정지 회원은 퀘스트 목록 API에 접근할 수 없고 정지 회원 오류를 받는다")
    void rejectsSuspendedUserFromQuestApi() throws Exception {
        String subject = UUID.randomUUID().toString();
        userRepository.saveAndFlush(User.builder()
                .displayName("정지 회원")
                .oidcIssuer(OIDC_ISSUER)
                .oidcSubject(subject)
                .status(UserStatus.SUSPENDED)
                .build());

        mockMvc.perform(get("/api/quests")
                        .with(authenticatedJwt(subject, "정지 회원", "suspended@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("APP-008"))
                .andExpect(jsonPath("$.message").value("정지된 회원입니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("관리자 권한이 없는 회원은 관리자 API에 접근할 수 없고 일반 권한 오류를 받는다")
    void rejectsRegularUserFromAdminApi() throws Exception {
        String subject = UUID.randomUUID().toString();

        mockMvc.perform(get("/api/admin/quests")
                        .with(authenticatedJwt(subject, "일반 회원", "user@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("APP-009"))
                .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("관리자는 퀘스트를 생성하고 비활성 상태의 결과를 받는다")
    void createsQuestAsAdmin() throws Exception {
        String subject = UUID.randomUUID().toString();
        long questCountBefore = questRepository.count();

        mockMvc.perform(post("/api/admin/quests")
                        .with(authenticatedAdminJwt(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "관리자 생성 퀘스트",
                                  "description": "생성 API 통합 테스트"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.questId").isNumber())
                .andExpect(jsonPath("$.title").value("관리자 생성 퀘스트"))
                .andExpect(jsonPath("$.description").value("생성 API 통합 테스트"))
                .andExpect(jsonPath("$.isActive").value(false));

        questRepository.flush();
        assertEquals(questCountBefore + 1, questRepository.count());
    }

    @Test
    @DisplayName("일반 회원은 퀘스트 생성 API에 접근할 수 없다")
    void rejectsRegularUserFromQuestCreation() throws Exception {
        String subject = UUID.randomUUID().toString();
        long questCountBefore = questRepository.count();

        mockMvc.perform(post("/api/admin/quests")
                        .with(authenticatedJwt(subject, "일반 회원", "user@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "생성되면 안 되는 퀘스트",
                                  "description": "권한 확인 테스트"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APP-009"));

        assertEquals(questCountBefore, questRepository.count());
    }

    @Test
    @DisplayName("관리자는 활성·비활성 퀘스트 전체를 ID 순으로 조회한다")
    void returnsAllQuestsInIdOrderForAdmin() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Quest activeQuest = Quest.builder()
                .title("활성 퀘스트 " + suffix)
                .description("관리자 목록 테스트")
                .build();
        activeQuest.active();
        activeQuest = questRepository.saveAndFlush(activeQuest);

        Quest inactiveQuest = questRepository.saveAndFlush(Quest.builder()
                .title("비활성 퀘스트 " + suffix)
                .description("관리자 목록 테스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].questId").value(activeQuest.getId()))
                .andExpect(jsonPath("$.content[0].title").value(activeQuest.getTitle()))
                .andExpect(jsonPath("$.content[0].isActive").value(true))
                .andExpect(jsonPath("$.content[1].questId").value(inactiveQuest.getId()))
                .andExpect(jsonPath("$.content[1].title").value(inactiveQuest.getTitle()))
                .andExpect(jsonPath("$.content[1].isActive").value(false))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    @DisplayName("관리자는 활성 상태 필터로 활성 퀘스트만 조회한다")
    void returnsOnlyActiveQuestsForAdminFilter() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Quest activeQuest = Quest.builder()
                .title("필터 활성 퀘스트 " + suffix)
                .description("활성 상태 필터 테스트")
                .build();
        activeQuest.active();
        activeQuest = questRepository.saveAndFlush(activeQuest);
        questRepository.saveAndFlush(Quest.builder()
                .title("필터 비활성 퀘스트 " + suffix)
                .description("활성 상태 필터 테스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .param("isActive", "true")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(activeQuest.getId()))
                .andExpect(jsonPath("$.content[0].isActive").value(true))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    @DisplayName("관리자는 비활성 상태 필터로 비활성 퀘스트만 조회한다")
    void returnsOnlyInactiveQuestsForAdminFilter() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Quest activeQuest = Quest.builder()
                .title("필터 활성 퀘스트 " + suffix)
                .description("비활성 상태 필터 테스트")
                .build();
        activeQuest.active();
        questRepository.saveAndFlush(activeQuest);
        Quest inactiveQuest = questRepository.saveAndFlush(Quest.builder()
                .title("필터 비활성 퀘스트 " + suffix)
                .description("비활성 상태 필터 테스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .param("isActive", "false")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(inactiveQuest.getId()))
                .andExpect(jsonPath("$.content[0].isActive").value(false))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    @DisplayName("관리자 퀘스트 목록은 페이지 번호와 크기에 따라 나누어 조회한다")
    void paginatesAdminQuestList() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Quest firstQuest = questRepository.saveAndFlush(Quest.builder()
                .title("페이지 첫 번째 " + suffix)
                .description("페이지네이션 테스트")
                .build());
        Quest secondQuest = questRepository.saveAndFlush(Quest.builder()
                .title("페이지 두 번째 " + suffix)
                .description("페이지네이션 테스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .param("page", "0")
                        .param("size", "1")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(firstQuest.getId()))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.page.hasNext").value(true));

        mockMvc.perform(get("/api/admin/quests")
                        .param("page", "1")
                        .param("size", "1")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(secondQuest.getId()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.hasNext").value(false));
    }

    @Test
    @DisplayName("관리자는 허용된 제목 정렬로 퀘스트를 조회한다")
    void sortsAdminQuestListByAllowedTitle() throws Exception {
        questRepository.saveAndFlush(Quest.builder()
                .title("Z 정렬 퀘스트")
                .description("허용 정렬 테스트")
                .build());
        questRepository.saveAndFlush(Quest.builder()
                .title("A 정렬 퀘스트")
                .description("허용 정렬 테스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .param("sort", "title,asc")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].title").value("A 정렬 퀘스트"))
                .andExpect(jsonPath("$.content[1].title").value("Z 정렬 퀘스트"));
    }

    @Test
    @DisplayName("관리자 목록은 같은 정렬값에서 ID 오름차순으로 페이지를 나눈다")
    void usesIdAsTieBreakerForAdminQuestPages() throws Exception {
        String sameTitle = "같은 제목 퀘스트";
        Quest firstQuest = questRepository.saveAndFlush(Quest.builder()
                .title(sameTitle)
                .description("첫 번째 퀘스트")
                .build());
        Quest secondQuest = questRepository.saveAndFlush(Quest.builder()
                .title(sameTitle)
                .description("두 번째 퀘스트")
                .build());
        Quest thirdQuest = questRepository.saveAndFlush(Quest.builder()
                .title(sameTitle)
                .description("세 번째 퀘스트")
                .build());

        mockMvc.perform(get("/api/admin/quests")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "title,asc")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].questId").value(firstQuest.getId()))
                .andExpect(jsonPath("$.content[1].questId").value(secondQuest.getId()))
                .andExpect(jsonPath("$.page.hasNext").value(true));

        mockMvc.perform(get("/api/admin/quests")
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "title,asc")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(thirdQuest.getId()))
                .andExpect(jsonPath("$.page.hasNext").value(false));
    }

    @Test
    @DisplayName("관리자는 허용되지 않은 정렬 필드를 요청하면 400을 받는다")
    void rejectsAdminQuestSortByUnsupportedField() throws Exception {
        mockMvc.perform(get("/api/admin/quests")
                        .param("sort", "questId,desc")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.details.fieldErrors[0].field").value("sort"))
                .andExpect(jsonPath("$.details.fieldErrors[0].message")
                        .value("허용되지 않는 정렬 기준입니다."));
    }

    @Test
    @DisplayName("관리자는 허용·미허용 정렬 필드를 함께 요청해도 400을 받는다")
    void rejectsAdminQuestSortWhenAnyFieldIsUnsupported() throws Exception {
        mockMvc.perform(get("/api/admin/quests")
                        .param("sort", "title,asc", "questId,desc")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.details.fieldErrors[0].field").value("sort"))
                .andExpect(jsonPath("$.details.fieldErrors[0].message")
                        .value("허용되지 않는 정렬 기준입니다."));
    }

    @Test
    @DisplayName("요청한 페이지 크기가 최대값을 넘으면 최대값으로 제한한다")
    void capsAdminQuestPageSizeAtConfiguredMaximum() throws Exception {
        mockMvc.perform(get("/api/admin/quests")
                        .param("size", "1000")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    @DisplayName("관리자는 비활성 퀘스트를 활성화할 수 있다")
    void activatesQuestAsAdmin() throws Exception {
        String subject = UUID.randomUUID().toString();
        Quest quest = questRepository.saveAndFlush(Quest.builder()
                .title("활성화 대상 퀘스트")
                .description("관리자 활성화 API 테스트")
                .build());

        assertFalse(quest.getIsActive());

        mockMvc.perform(patch("/api/admin/quests/{questId}/activate", quest.getId())
                        .with(authenticatedAdminJwt(subject)))
                .andExpect(status().isNoContent());

        questRepository.flush();
        assertTrue(questRepository.findById(quest.getId()).orElseThrow().getIsActive());
    }

    @Test
    @DisplayName("일반 회원은 퀘스트 활성화 API에 접근할 수 없다")
    void rejectsRegularUserFromQuestActivation() throws Exception {
        String subject = UUID.randomUUID().toString();
        Quest quest = questRepository.saveAndFlush(Quest.builder()
                .title("활성화 권한 테스트 퀘스트")
                .description("일반 회원은 활성화할 수 없음")
                .build());

        mockMvc.perform(patch("/api/admin/quests/{questId}/activate", quest.getId())
                        .with(authenticatedJwt(subject, "일반 회원", "user@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APP-009"));

        assertFalse(questRepository.findById(quest.getId()).orElseThrow().getIsActive());
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트를 활성화하면 404를 반환한다")
    void returnsNotFoundWhenActivatingNonexistentQuest() throws Exception {
        mockMvc.perform(patch("/api/admin/quests/{questId}/activate", Long.MAX_VALUE)
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUE-005"));
    }

    @Test
    @DisplayName("관리자는 활성 퀘스트를 비활성화할 수 있다")
    void deactivatesQuestAsAdmin() throws Exception {
        Quest quest = Quest.builder()
                .title("비활성화 대상 퀘스트")
                .description("관리자 비활성화 API 테스트")
                .build();
        quest.active();
        quest = questRepository.saveAndFlush(quest);

        mockMvc.perform(patch("/api/admin/quests/{questId}/deactivate", quest.getId())
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isNoContent());

        questRepository.flush();
        assertFalse(questRepository.findById(quest.getId()).orElseThrow().getIsActive());
    }

    @Test
    @DisplayName("일반 회원은 퀘스트 비활성화 API에 접근할 수 없다")
    void rejectsRegularUserFromQuestDeactivation() throws Exception {
        Quest quest = Quest.builder()
                .title("비활성화 권한 테스트 퀘스트")
                .description("일반 회원은 비활성화할 수 없음")
                .build();
        quest.active();
        quest = questRepository.saveAndFlush(quest);

        mockMvc.perform(patch("/api/admin/quests/{questId}/deactivate", quest.getId())
                        .with(authenticatedJwt(
                                UUID.randomUUID().toString(),
                                "일반 회원",
                                "user@example.com"
                        )))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APP-009"));

        assertTrue(questRepository.findById(quest.getId()).orElseThrow().getIsActive());
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트를 비활성화하면 404를 반환한다")
    void returnsNotFoundWhenDeactivatingNonexistentQuest() throws Exception {
        mockMvc.perform(patch("/api/admin/quests/{questId}/deactivate", Long.MAX_VALUE)
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUE-005"));
    }

    @Test
    @DisplayName("관리자는 퀘스트 정보를 수정하고 기존 활성 상태를 유지한다")
    void updatesQuestAsAdmin() throws Exception {
        Quest quest = Quest.builder()
                .title("수정 전 퀘스트")
                .description("수정 전 설명")
                .build();
        quest.active();
        quest = questRepository.saveAndFlush(quest);

        mockMvc.perform(put("/api/admin/quests/{questId}", quest.getId())
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "수정된 퀘스트",
                                  "description": "수정된 설명"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questId").value(quest.getId()))
                .andExpect(jsonPath("$.title").value("수정된 퀘스트"))
                .andExpect(jsonPath("$.description").value("수정된 설명"))
                .andExpect(jsonPath("$.isActive").value(true));

        Quest updatedQuest = questRepository.findById(quest.getId()).orElseThrow();
        assertEquals("수정된 퀘스트", updatedQuest.getTitle());
        assertEquals("수정된 설명", updatedQuest.getDescription());
        assertTrue(updatedQuest.getIsActive());
    }

    @Test
    @DisplayName("일반 회원은 퀘스트 수정 API에 접근할 수 없다")
    void rejectsRegularUserFromQuestUpdate() throws Exception {
        Quest quest = questRepository.saveAndFlush(Quest.builder()
                .title("수정되지 않을 퀘스트")
                .description("권한 테스트")
                .build());

        mockMvc.perform(put("/api/admin/quests/{questId}", quest.getId())
                        .with(authenticatedJwt(
                                UUID.randomUUID().toString(),
                                "일반 회원",
                                "user@example.com"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "변경 시도",
                                  "description": "변경되면 안 됨"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APP-009"));

        Quest unchangedQuest = questRepository.findById(quest.getId()).orElseThrow();
        assertEquals("수정되지 않을 퀘스트", unchangedQuest.getTitle());
        assertEquals("권한 테스트", unchangedQuest.getDescription());
    }

    @Test
    @DisplayName("존재하지 않는 퀘스트를 수정하면 404를 반환한다")
    void returnsNotFoundWhenUpdatingNonexistentQuest() throws Exception {
        mockMvc.perform(put("/api/admin/quests/{questId}", Long.MAX_VALUE)
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "수정된 퀘스트",
                                  "description": "수정된 설명"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUE-005"));
    }

    @Test
    @DisplayName("퀘스트 수정 제목이 비어 있으면 요청을 거부한다")
    void rejectsQuestUpdateWithBlankTitle() throws Exception {
        Quest quest = questRepository.saveAndFlush(Quest.builder()
                .title("기존 퀘스트")
                .description("검증 대상")
                .build());

        mockMvc.perform(put("/api/admin/quests/{questId}", quest.getId())
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": " ",
                                  "description": "검증 실패 예상"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.details.fieldErrors[*].field").value(hasItem("title")));

        assertEquals("기존 퀘스트", questRepository.findById(quest.getId()).orElseThrow().getTitle());
    }

    @Test
    @DisplayName("퀘스트 제목이 비어 있으면 생성 요청을 거부한다")
    void rejectsQuestCreationWithBlankTitle() throws Exception {
        mockMvc.perform(post("/api/admin/quests")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": " ",
                                  "description": "제목 검증 테스트"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.details.fieldErrors[*].field").value(hasItem("title")));
    }

    @Test
    @DisplayName("퀘스트 제목이 50자를 초과하면 생성 요청을 거부한다")
    void rejectsQuestCreationWithTitleLongerThan50Characters() throws Exception {
        String title = "가".repeat(51);

        mockMvc.perform(post("/api/admin/quests")
                        .with(authenticatedAdminJwt(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "제목 길이 검증 테스트"
                                }
                                """.formatted(title)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.details.fieldErrors[*].field").value(hasItem("title")));
    }

    @Test
    @DisplayName("퀘스트 목록에는 활성 퀘스트만 포함된다")
    void returnsOnlyActiveQuests() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String activeTitle = "활성 퀘스트 " + suffix;
        String inactiveTitle = "비활성 퀘스트 " + suffix;

        Quest activeQuest = Quest.builder()
                .title(activeTitle)
                .description("사용자에게 공개된 퀘스트")
                .build();
        activeQuest.active();

        Quest inactiveQuest = Quest.builder()
                .title(inactiveTitle)
                .description("사용자에게 공개되지 않은 퀘스트")
                .build();

        questRepository.save(activeQuest);
        questRepository.save(inactiveQuest);
        questRepository.flush();

        mockMvc.perform(get("/api/quests")
                        .param("isActive", "false")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value(activeTitle))
                .andExpect(jsonPath("$.content[*].title").value(not(hasItem(inactiveTitle))))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    @DisplayName("일반 퀘스트 목록에서 정렬을 요청하면 400을 반환한다")
    void rejectsSortRequestForActiveQuestList() throws Exception {
        mockMvc.perform(get("/api/quests")
                        .param("sort", "id,desc")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"))
                .andExpect(jsonPath("$.message").value("요청 값이 유효하지 않습니다."))
                .andExpect(jsonPath("$.details.fieldErrors[0].field").value("sort"))
                .andExpect(jsonPath("$.details.fieldErrors[0].message")
                        .value("정렬을 지원하지 않습니다."));
    }

    @Test
    @DisplayName("요청한 페이지 크기는 최대값으로 제한한다")
    void capsActiveQuestPageSizeAtConfiguredMaximum() throws Exception {
        mockMvc.perform(get("/api/quests")
                        .param("size", "1000")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    @DisplayName("퀘스트 목록은 ID 오름차순으로 페이지 단위 반환한다")
    void paginatesActiveQuestsOnly() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Quest firstQuest = saveActiveQuest("첫 활성 퀘스트 " + suffix);
        Quest secondQuest = saveActiveQuest("둘째 활성 퀘스트 " + suffix);
        Quest thirdQuest = saveActiveQuest("셋째 활성 퀘스트 " + suffix);
        questRepository.saveAndFlush(Quest.builder()
                .title("비활성 퀘스트 " + suffix)
                .description("목록에 노출되면 안 되는 퀘스트")
                .build());

        mockMvc.perform(get("/api/quests")
                        .param("page", "0")
                        .param("size", "2")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(firstQuest.getId()))
                .andExpect(jsonPath("$.content[1].id").value(secondQuest.getId()))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.page.hasNext").value(true));

        mockMvc.perform(get("/api/quests")
                        .param("page", "1")
                        .param("size", "2")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(thirdQuest.getId()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.hasNext").value(false));
    }

    @Test
    @DisplayName("활성 퀘스트 상세 정보를 조회할 수 있다")
    void returnsActiveQuestDetails() throws Exception {
        Quest quest = Quest.builder()
                .title("상세 조회 퀘스트")
                .description("활성 퀘스트 상세 정보")
                .build();
        quest.active();
        Quest savedQuest = questRepository.save(quest);
        questRepository.flush();

        mockMvc.perform(get("/api/quests/{questId}", savedQuest.getId())
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedQuest.getId()))
                .andExpect(jsonPath("$.title").value("상세 조회 퀘스트"))
                .andExpect(jsonPath("$.description").value("활성 퀘스트 상세 정보"));
    }

    @Test
    @DisplayName("비활성 퀘스트 상세 조회는 404를 반환한다")
    void returnsNotFoundForInactiveQuest() throws Exception {
        Quest quest = questRepository.save(
                Quest.builder()
                        .title("비활성 퀘스트")
                        .description("조회할 수 없는 퀘스트")
                        .build()
        );
        questRepository.flush();

        mockMvc.perform(get("/api/quests/{questId}", quest.getId())
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUE-001"))
                .andExpect(jsonPath("$.message").value("활성 퀘스트를 찾을 수 없습니다."));
    }

    @Test
    @DisplayName("인증되지 않은 요청은 퀘스트를 시작할 수 없다")
    void rejectsUnauthenticatedQuestStart() throws Exception {
        mockMvc.perform(post("/api/quests/{questId}/start", 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("인증된 사용자가 활성 퀘스트를 시작하면 진행 정보가 저장된다")
    void startsActiveQuestForAuthenticatedUser() throws Exception {
        String subject = UUID.randomUUID().toString();

        Quest quest = Quest.builder()
                .title("시작 API 테스트 퀘스트")
                .description("사용자가 시작할 수 있는 퀘스트")
                .build();
        quest.active();
        Quest savedQuest = questRepository.saveAndFlush(quest);

        mockMvc.perform(post("/api/quests/{questId}/start", savedQuest.getId())
                        .with(authenticatedJwt(subject, "테스트 회원", "test@example.com")))
                .andExpect(status().isNoContent());

        User user = userRepository.findByOidcIssuerAndOidcSubject(OIDC_ISSUER, subject)
                .orElseThrow();
        UserQuest userQuest = userQuestRepository
                .findByUserIdAndQuest_Id(user.getId(), savedQuest.getId())
                .orElseThrow();

        assertEquals(UserQuestStatus.IN_PROGRESS, userQuest.getStatus());
        assertNotNull(userQuest.getStartedAt());
        assertEquals(savedQuest.getId(), userQuest.getQuest().getId());
    }

    @Test
    @DisplayName("비활성 퀘스트는 시작할 수 없고 진행 정보도 저장하지 않는다")
    void rejectsStartingInactiveQuest() throws Exception {
        String subject = UUID.randomUUID().toString();
        Quest inactiveQuest = questRepository.saveAndFlush(Quest.builder()
                .title("비활성 시작 거부 퀘스트")
                .description("비활성 퀘스트는 시작할 수 없음")
                .build());

        mockMvc.perform(post("/api/quests/{questId}/start", inactiveQuest.getId())
                        .with(authenticatedJwt(subject, "테스트 회원", "test@example.com")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUE-001"));

        User user = userRepository.findByOidcIssuerAndOidcSubject(OIDC_ISSUER, subject)
                .orElseThrow();
        assertTrue(userQuestRepository.findByUserIdAndQuest_Id(user.getId(), inactiveQuest.getId()).isEmpty());
    }

    @Test
    @DisplayName("인증되지 않은 요청은 퀘스트를 완료할 수 없다")
    void rejectsUnauthenticatedQuestCompletion() throws Exception {
        mockMvc.perform(post("/api/quests/{questId}/complete", 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("인증된 사용자가 시작한 퀘스트를 완료하면 완료 정보가 기록된다")
    void completesStartedQuestForAuthenticatedUser() throws Exception {
        String subject = UUID.randomUUID().toString();
        RequestPostProcessor authentication = authenticatedJwt(
                subject,
                "테스트 회원",
                "test@example.com"
        );

        Quest quest = Quest.builder()
                .title("완료 API 테스트 퀘스트")
                .description("완료할 퀘스트")
                .build();
        quest.active();
        Quest savedQuest = questRepository.saveAndFlush(quest);

        mockMvc.perform(post("/api/quests/{questId}/start", savedQuest.getId())
                        .with(authentication))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/quests/{questId}/complete", savedQuest.getId())
                        .with(authentication))
                .andExpect(status().isNoContent());

        User user = userRepository.findByOidcIssuerAndOidcSubject(OIDC_ISSUER, subject)
                .orElseThrow();
        UserQuest userQuest = userQuestRepository
                .findByUserIdAndQuest_Id(user.getId(), savedQuest.getId())
                .orElseThrow();

        assertEquals(UserQuestStatus.COMPLETED, userQuest.getStatus());
        assertNotNull(userQuest.getCompletedAt());
        assertEquals(savedQuest.getId(), userQuest.getQuest().getId());
    }

    @Test
    @DisplayName("인증되지 않은 요청은 내 퀘스트 목록을 조회할 수 없다")
    void rejectsUnauthenticatedMyQuestRequest() throws Exception {
        mockMvc.perform(get("/api/quests/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("내 퀘스트 목록은 해당 회원의 퀘스트를 페이지 단위로 시작 시각 내림차순 반환한다")
    void paginatesMyQuestsInStartedAtDescendingOrder() throws Exception {
        String mySubject = UUID.randomUUID().toString();
        String anotherSubject = UUID.randomUUID().toString();

        Quest olderQuest = saveActiveQuest("내 오래된 퀘스트");
        Quest newerQuest = saveActiveQuest("내 최근 퀘스트");
        Quest anotherUsersQuest = saveActiveQuest("다른 회원의 퀘스트");

        startQuest(mySubject, olderQuest);
        startQuest(mySubject, newerQuest);
        startQuest(anotherSubject, anotherUsersQuest);

        mockMvc.perform(post("/api/quests/{questId}/complete", newerQuest.getId())
                        .with(authenticatedJwt(mySubject, "테스트 회원", "test@example.com")))
                .andExpect(status().isNoContent());

        User myUser = userRepository.findByOidcIssuerAndOidcSubject(OIDC_ISSUER, mySubject)
                .orElseThrow();
        UserQuest olderUserQuest = userQuestRepository
                .findByUserIdAndQuest_Id(myUser.getId(), olderQuest.getId())
                .orElseThrow();
        UserQuest newerUserQuest = userQuestRepository
                .findByUserIdAndQuest_Id(myUser.getId(), newerQuest.getId())
                .orElseThrow();

        jdbcTemplate.update(
                "UPDATE user_quests SET started_at = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-24T10:00:00Z")),
                olderUserQuest.getId()
        );
        jdbcTemplate.update(
                "UPDATE user_quests SET started_at = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-25T10:00:00Z")),
                newerUserQuest.getId()
        );

        mockMvc.perform(get("/api/quests/my?page=0&size=1")
                        .with(authenticatedJwt(mySubject, "테스트 회원", "test@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(newerQuest.getId()))
                .andExpect(jsonPath("$.content[0].title").value("내 최근 퀘스트"))
                .andExpect(jsonPath("$.content[0].userQuestStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].startedAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].completedAt").isNotEmpty())
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.page.hasNext").value(true))
                .andExpect(jsonPath("$.content[*].questId").value(not(hasItem(anotherUsersQuest.getId()))));

        mockMvc.perform(get("/api/quests/my?page=1&size=1")
                        .with(authenticatedJwt(mySubject, "테스트 회원", "test@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].questId").value(olderQuest.getId()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.hasNext").value(false));
    }

    @Test
    @DisplayName("내 퀘스트 목록에서 정렬을 요청하면 400을 반환한다")
    void rejectsSortRequestForMyQuestList() throws Exception {
        mockMvc.perform(get("/api/quests/my?sort=title")
                        .with(authenticatedJwtRequest()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APP-003"));
    }

    @Test
    @DisplayName("내 퀘스트 진행 정보가 없으면 빈 목록을 반환한다")
    void returnsEmptyListWhenIHaveNoQuests() throws Exception {
        String subject = UUID.randomUUID().toString();

        mockMvc.perform(get("/api/quests/my")
                        .with(authenticatedJwt(subject, "테스트 회원", "test@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(0))
                .andExpect(jsonPath("$.page.totalPages").value(0))
                .andExpect(jsonPath("$.page.hasNext").value(false));
    }

    private Quest saveActiveQuest(String title) {
        Quest quest = Quest.builder()
                .title(title)
                .description("내 퀘스트 목록 API 테스트")
                .build();
        quest.active();
        return questRepository.saveAndFlush(quest);
    }

    private void startQuest(String subject, Quest quest) throws Exception {
        mockMvc.perform(post("/api/quests/{questId}/start", quest.getId())
                        .with(authenticatedJwt(subject, "테스트 회원", "test@example.com")))
                .andExpect(status().isNoContent());
    }

    private RequestPostProcessor authenticatedJwt(
            String subject,
            String displayName,
            String email
    ) {
        return jwt().jwt(token -> token
                .claim("iss", OIDC_ISSUER)
                .subject(subject)
                .claim("name", displayName)
                .claim("email", email));
    }

    private RequestPostProcessor authenticatedJwtRequest() {
        return authenticatedJwt(
                UUID.randomUUID().toString(),
                "테스트 회원",
                "test@example.com"
        );
    }

    private RequestPostProcessor authenticatedAdminJwt(String subject) {
        return jwt()
                .jwt(token -> token
                        .claim("iss", OIDC_ISSUER)
                        .subject(subject))
                .authorities(new SimpleGrantedAuthority("ROLE_QUEST_ADMIN"));
    }
}
