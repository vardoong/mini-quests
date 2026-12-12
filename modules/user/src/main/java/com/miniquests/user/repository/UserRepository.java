package com.miniquests.user.repository;

import com.miniquests.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO public.users (display_name, oidc_issuer, oidc_subject, email)
            VALUES (:displayName, :oidcIssuer, :oidcSubject, :email)
            ON CONFLICT ON CONSTRAINT uq_users_oidc DO NOTHING
            """, nativeQuery = true)
    void insertIfNotExists(
            @Param("displayName") String displayName,
            @Param("oidcIssuer") String oidcIssuer,
            @Param("oidcSubject") String oidcSubject,
            @Param("email") String email
    );

    Optional<User> findByOidcIssuerAndOidcSubject(
            String oidcIssuer,
            String oidcSubject
    );

    long countByOidcIssuerAndOidcSubject(String oidcIssuer, String oidcSubject);
}
