package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysLogininfor;
import com.xq.knowledge.domain.vo.LoginLogVo;
import com.xq.knowledge.mapper.SysLogininforMapper;
import com.xq.knowledge.service.LoginLogService;
import com.xq.knowledge.utils.ClientDevice;
import com.xq.knowledge.utils.ClientIp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/** 登录日志 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginLogServiceImpl implements LoginLogService {

    private final SysLogininforMapper logininforMapper;

    @Override
    public void record(String userName, String nickName, boolean success, String message) {
        try {
            SysLogininfor row = new SysLogininfor();
            row.setUserName(userName == null ? "" : userName);
            row.setNickName(nickName == null ? "" : nickName);
            row.setIpaddr(ClientIp.current());
            row.setDeviceType(ClientDevice.current());
            row.setStatus(success ? "0" : "1");
            row.setMsg(message == null ? "" : message);
            row.setLoginTime(LocalDateTime.now());
            logininforMapper.insert(row);
        } catch (Exception exception) {
            log.warn("写入登录日志失败: {}", exception.getMessage());
        }
    }

    @Override
    public PageResult<LoginLogVo> list(
            Long page, Long size, String userName, String nickName, String status, String deviceType
    ) {
        Page<SysLogininfor> result = logininforMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysLogininfor>lambdaQuery()
                        .like(StringUtils.hasText(userName), SysLogininfor::getUserName, trim(userName))
                        .like(StringUtils.hasText(nickName), SysLogininfor::getNickName, trim(nickName))
                        .eq(StringUtils.hasText(status), SysLogininfor::getStatus, status)
                        .eq(StringUtils.hasText(deviceType), SysLogininfor::getDeviceType, deviceType)
                        .orderByDesc(SysLogininfor::getInfoId));
        return PageResult.of(result, row -> new LoginLogVo(
                row.getInfoId(),
                row.getUserName(),
                row.getNickName(),
                row.getIpaddr(),
                row.getDeviceType(),
                row.getStatus(),
                row.getMsg(),
                row.getLoginTime()));
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
