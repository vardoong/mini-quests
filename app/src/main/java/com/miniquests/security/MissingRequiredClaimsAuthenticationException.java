package com.miniquests.security;

import com.miniquests.error.AppErrorCode;
import org.springframework.security.core.AuthenticationException;

public class MissingRequiredClaimsAuthenticationException extends AuthenticationException {

    public MissingRequiredClaimsAuthenticationException() {
        super(AppErrorCode.MISSING_REQUIRED_CLAIMS.message());
    }
}
