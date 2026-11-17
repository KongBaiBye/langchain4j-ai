package com.xq.knowledge.domain.vo;

import java.util.List;

public record ProfileVo(
        Long userId,
        String userName,
        String nickName,
        List<String> roles,
        List<String> permissions
) {
}
