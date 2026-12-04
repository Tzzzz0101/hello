package com.lab.emp.ops.aspect;

import com.lab.emp.common.BusinessException;
import com.lab.emp.common.ResultCode;
import com.lab.emp.dto.LoginDTO;
import com.lab.emp.dto.LoginUser;
import com.lab.emp.ops.entity.SysLoginLog;
import com.lab.emp.ops.service.LoginLogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

/**
 * 登录日志切面（模块③）：记录每次登录尝试，并对同一用户名做失败次数风控。
 * <p>规则：同一用户名 15 分钟内失败满 5 次即临时锁定，锁定期间的尝试也留痕；
 * 登录成功不清除历史失败（窗口自然滑动），避免"成功一次就洗白"的绕过。</p>
 */
@Aspect
@Component
public class LoginLogAspect {

    private static final Logger log = LoggerFactory.getLogger(LoginLogAspect.class);

    static final int MAX_FAILS = 5;
    static final int WINDOW_MINUTES = 15;

    private final LoginLogService loginLogService;

    public LoginLogAspect(LoginLogService loginLogService) {
        this.loginLogService = loginLogService;
    }

    @Around("execution(* com.lab.emp.service.AuthService.login(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        String username = usernameOf(pjp.getArgs());

        if (username != null && loginLogService.countRecentFails(username, WINDOW_MINUTES) >= MAX_FAILS) {
            record(username, null, false, "失败次数过多，已临时锁定");
            log.warn("登录被锁定：username={}, 窗口={} 分钟", username, WINDOW_MINUTES);
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(),
                    "登录失败次数过多，请 " + WINDOW_MINUTES + " 分钟后再试");
        }

        try {
            Object result = pjp.proceed();
            record(username, result instanceof LoginUser ? (LoginUser) result : null, true, null);
            return result;
        } catch (Throwable ex) {
            record(username, null, false, ex.getMessage());
            throw ex;
        }
    }

    private void record(String username, LoginUser user, boolean success, String reason) {
        SysLoginLog entry = new SysLoginLog();
        entry.setUsername(username);
        entry.setUserId(user == null ? null : user.getUserId());
        entry.setSuccess(success ? 1 : 0);
        entry.setFailReason(truncate(reason, 200));
        entry.setLoginTime(LocalDateTime.now());

        HttpServletRequest request = currentRequest();
        if (request != null) {
            entry.setIp(clientIp(request));
            entry.setUserAgent(truncate(request.getHeader("User-Agent"), 300));
        }
        loginLogService.record(entry);
    }

    private String usernameOf(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof LoginDTO) {
                String username = ((LoginDTO) arg).getUsername();
                return username == null ? null : username.trim();
            }
        }
        return null;
    }

    private String truncate(String text, int limit) {
        if (text == null) {
            return null;
        }
        return text.length() <= limit ? text : text.substring(0, limit) + "...";
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}