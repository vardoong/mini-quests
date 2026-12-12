package com.miniquests.user.application;

import com.miniquests.user.domain.User;
import com.miniquests.user.domain.UserStatus;
import com.miniquests.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public User getOrCreate(
            String displayName,
            String oidcIssuer,
            String oidcSubject,
            String email
    ) {
        Optional<User> userOptional = userRepository.findByOidcIssuerAndOidcSubject(oidcIssuer, oidcSubject);

        if (userOptional.isPresent()) {
            return userOptional.get();
        }

        userRepository.insertIfNotExists(displayName, oidcIssuer, oidcSubject, email);

        return userRepository.findByOidcIssuerAndOidcSubject(oidcIssuer, oidcSubject)
                .orElseThrow(() -> new IllegalStateException("회원 생성 후 조회에 실패했습니다."));
    }

    @Transactional(readOnly = true)
    public Boolean isSuspendedUser(
            String oidcIssuer,
            String oidcSubject
    ) {
        Optional<User> userOptional = userRepository.findByOidcIssuerAndOidcSubject(oidcIssuer, oidcSubject);
        return userOptional.isPresent() && userOptional.get().getStatus() == UserStatus.SUSPENDED;
    }

}
