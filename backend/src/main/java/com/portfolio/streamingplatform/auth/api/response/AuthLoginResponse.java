package com.portfolio.streamingplatform.auth.api.response;

import java.util.List;

public record AuthLoginResponse(
        String username,
        List<String> roles
) {
}
