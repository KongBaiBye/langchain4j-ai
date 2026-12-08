package com.xq.knowledge.service;

import com.xq.knowledge.domain.SysLogininfor;
import com.xq.knowledge.domain.SysOperLog;
import com.xq.knowledge.mapper.SysLogininforMapper;
import com.xq.knowledge.mapper.SysOperLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** 日志异步落库，避免拖慢主请求 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogAsyncWriter {

    private final SysLogininforMapper logininforMapper;
    private final SysOperLogMapper operLogMapper;

    /** 异步写入登录日志 */
    @Async
    public void saveLogin(SysLogininfor row) {
        try {
            logininforMapper.insert(row);
        } catch (Exception exception) {
            log.warn("异步写入登录日志失败: {}", exception.getMessage());
        }
    }

    /** 异步写入操作日志 */
    @Async
    public void saveOper(SysOperLog row) {
        try {
            operLogMapper.insert(row);
        } catch (Exception exception) {
            log.warn("异步写入操作日志失败: {}", exception.getMessage());
        }
    }
}
