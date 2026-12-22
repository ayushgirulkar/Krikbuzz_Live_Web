package com.krikbuzz.auth;

public record AuthenticatedUser(
        Long id,
        String email,
        String name,
        Role role
) {}
