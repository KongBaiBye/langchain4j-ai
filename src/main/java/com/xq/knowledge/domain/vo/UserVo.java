package com.xq.knowledge.domain.vo;

import java.util.List;

public record UserVo(
        Long userId,
        String userName,
        String nickName,
        String status,
        String remark,
        List<Long> roleIds,
        List<String> roleNames
) {
}
