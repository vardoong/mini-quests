package com.miniquests.user.application;

import com.miniquests.user.domain.User;
import com.miniquests.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class UserServiceConcurrencyIntegrationTest {

    private static final String OIDC_ISSUER = "https://issuer.example";

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    private String subject;

    @AfterEach
    void cleanCreatedUser() {
        if (subject == null) {
            return;
        }

        userRepository.findByOidcIssuerAndOidcSubject(OIDC_ISSUER, subject)
                .ifPresent(user -> userRepository.deleteById(user.getId()));
    }

    @Test
    @DisplayName("첫 로그인 요청이 동시에 들어와도 회원은 한 명만 생성한다")
    void createsOnlyOneUserForConcurrentFirstLoginRequests() throws Exception {
        subject = UUID.randomUUID().toString();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        Callable<User> request = () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("동시 요청 시작 신호를 받지 못했습니다.");
            }

            return userService.getOrCreate("동시 로그인 회원", OIDC_ISSUER, subject, null);
        };

        try {
            Future<User> firstRequest = executor.submit(request);
            Future<User> secondRequest = executor.submit(request);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            List<User> results = List.of(
                    firstRequest.get(10, TimeUnit.SECONDS),
                    secondRequest.get(10, TimeUnit.SECONDS)
            );

            assertEquals(results.get(0).getId(), results.get(1).getId());
            assertEquals(1, userRepository.countByOidcIssuerAndOidcSubject(OIDC_ISSUER, subject));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
