package com.enterprise.portal.dto.response;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Long userId,
        Long tenantId,
        String fullName,
        String email,
        List<String> roles
) {
}
