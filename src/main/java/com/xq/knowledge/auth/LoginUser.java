package com.xq.knowledge.auth;

import java.util.List;

public record LoginUser(
        Long userId,
        String userName,
        String nickName,
        List<String> roles,
        List<String> permissions
) {
}
