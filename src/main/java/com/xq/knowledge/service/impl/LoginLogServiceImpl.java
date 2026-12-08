package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysLogininfor;
import com.xq.knowledge.domain.vo.LoginLogVo;
import com.xq.knowledge.mapper.SysLogininforMapper;
import com.xq.knowledge.service.LogAsyncWriter;
import com.xq.knowledge.service.LoginLogService;
import com.xq.knowledge.utils.ClientDevice;
import com.xq.knowledge.utils.ClientIp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Writer;
import java.time.LocalDateTime;
import java.util.List;

/** 登录日志 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginLogServiceImpl implements LoginLogService {

    private final SysLogininforMapper logininforMapper;
    private final LogAsyncWriter logAsyncWriter;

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
            logAsyncWriter.saveLogin(row);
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
        return PageResult.of(result, this::toVo);
    }

    @Override
    public void clear(Integer beforeDays) {
        if (beforeDays == null) {
            logininforMapper.delete(Wrappers.lambdaQuery());
            return;
        }
        if (beforeDays < 0) {
            throw new IllegalArgumentException("天数不能为负");
        }
        logininforMapper.delete(Wrappers.<SysLogininfor>lambdaQuery()
                .lt(SysLogininfor::getLoginTime, LocalDateTime.now().minusDays(beforeDays)));
    }

    @Override
    public void export(Writer writer) throws Exception {
        writer.write('\ufeff');
        writer.write("账号,昵称,设备,IP,状态,说明,时间\n");
        List<SysLogininfor> rows = logininforMapper.selectList(
                Wrappers.<SysLogininfor>lambdaQuery().orderByDesc(SysLogininfor::getInfoId).last("limit 10000"));
        for (SysLogininfor row : rows) {
            writer.write(csv(
                    row.getUserName(),
                    row.getNickName(),
                    row.getDeviceType(),
                    row.getIpaddr(),
                    "0".equals(row.getStatus()) ? "成功" : "失败",
                    row.getMsg(),
                    row.getLoginTime() == null ? "" : row.getLoginTime().toString()));
            writer.write('\n');
        }
        writer.flush();
    }

    private LoginLogVo toVo(SysLogininfor row) {
        return new LoginLogVo(
                row.getInfoId(),
                row.getUserName(),
                row.getNickName(),
                row.getIpaddr(),
                row.getDeviceType(),
                row.getStatus(),
                row.getMsg(),
                row.getLoginTime());
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String csv(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String value = values[i] == null ? "" : values[i];
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                sb.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }
}
