package com.miniquests.error;

import org.springframework.security.access.AccessDeniedException;

public class UserSuspendedException extends AccessDeniedException {
    public UserSuspendedException() {
        super("User is suspended");
    }
}
