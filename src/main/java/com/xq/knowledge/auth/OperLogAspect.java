package com.xq.knowledge.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xq.knowledge.domain.SysMenu;
import com.xq.knowledge.domain.SysOperLog;
import com.xq.knowledge.mapper.SysMenuMapper;
import com.xq.knowledge.service.LogAsyncWriter;
import com.xq.knowledge.utils.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带 {@link RequiresPerm} 的写操作落库。
 * title 用菜单名，oper_perms 留权限标识。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    private static final int TEXT_LIMIT = 2000;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final LogAsyncWriter logAsyncWriter;
    private final SysMenuMapper menuMapper;
    private final Map<String, String> titleCache = new ConcurrentHashMap<>();

    @Around("@annotation(permission)")
    public Object around(ProceedingJoinPoint point, RequiresPerm permission) throws Throwable {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes == null ? null : attributes.getRequest();
        String httpMethod = request == null || request.getMethod() == null
                ? ""
                : request.getMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(httpMethod) || "OPTIONS".equals(httpMethod)) {
            return point.proceed();
        }

        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = point.proceed();
            return result;
        } catch (Throwable throwable) {
            error = throwable;
            throw throwable;
        } finally {
            save(point, permission, request, httpMethod, start, result, error);
        }
    }

    private void save(
            ProceedingJoinPoint point,
            RequiresPerm permission,
            HttpServletRequest request,
            String httpMethod,
            long start,
            Object result,
            Throwable error
    ) {
        try {
            String perms = permission.value();
            MethodSignature signature = (MethodSignature) point.getSignature();
            SysOperLog row = new SysOperLog();
            row.setTitle(titleOf(perms));
            row.setOperPerms(perms);
            row.setBusinessType(businessType(httpMethod));
            row.setMethod(signature.getDeclaringTypeName() + "." + signature.getName());
            row.setRequestMethod(httpMethod);
            row.setOperUrl(request == null ? "" : request.getRequestURI());
            row.setOperIp(ClientIp.current());
            LoginUser user = AuthContext.get();
            row.setOperName(user == null ? "" : user.userName());
            row.setOperParam(params(point.getArgs()));
            row.setJsonResult(error == null ? textOf(result) : "");
            row.setStatus(error == null ? 0 : 1);
            row.setErrorMsg(error == null ? "" : truncate(error.getMessage(), TEXT_LIMIT));
            row.setOperTime(LocalDateTime.now());
            row.setCostTime(System.currentTimeMillis() - start);
            logAsyncWriter.saveOper(row);
        } catch (Exception exception) {
            log.warn("写入操作日志失败: {}", exception.getMessage());
        }
    }

    private String titleOf(String perms) {
        if (!StringUtils.hasText(perms)) {
            return "";
        }
        return titleCache.computeIfAbsent(perms, key -> {
            SysMenu menu = menuMapper.selectOne(Wrappers.<SysMenu>lambdaQuery()
                    .select(SysMenu::getMenuName)
                    .eq(SysMenu::getPerms, key)
                    .last("limit 1"));
            return menu == null || !StringUtils.hasText(menu.getMenuName()) ? key : menu.getMenuName();
        });
    }

    private static int businessType(String httpMethod) {
        return switch (httpMethod) {
            case "POST" -> 1;
            case "PUT", "PATCH" -> 2;
            case "DELETE" -> 3;
            default -> 0;
        };
    }

    private String params(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> values = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile
                    || arg instanceof MultipartFile[]) {
                continue;
            }
            values.add(arg);
        }
        if (values.isEmpty()) {
            return "";
        }
        Object payload = values.size() == 1 ? values.getFirst() : values;
        String text = textOf(payload);
        return text.replaceAll("(?i)\"password\"\\s*:\\s*\"[^\"]*\"", "\"password\":\"***\"")
                .replaceAll("(?i)password=[^,\\]\\}]+", "password=***");
    }

    private static String textOf(Object value) {
        if (value == null) {
            return "";
        }
        try {
            return truncate(JSON.writeValueAsString(value), TEXT_LIMIT);
        } catch (Exception exception) {
            return truncate(String.valueOf(value), TEXT_LIMIT);
        }
    }

    private static String truncate(String value, int limit) {
        if (value == null) {
            return "";
        }
        return value.length() <= limit ? value : value.substring(0, limit);
    }
}
