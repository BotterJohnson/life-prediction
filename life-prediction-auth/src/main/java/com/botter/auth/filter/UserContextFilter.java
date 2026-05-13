package com.botter.auth.filter;

import com.botter.auth.context.UserContext;
import com.botter.auth.context.UserContextHolder;
import com.botter.auth.entity.AuthUserEntity;
import com.botter.auth.service.IAuthUserService;
import jakarta.annotation.Resource;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 用户上下文过滤器
 * 从 Gateway 传递的 Header 中获取用户信息（包括角色和权限）
 * Gateway 已经查询过权限并缓存到 Redis，这里直接从 Header 读取，不再查数据库
 * 
 * @author Botter
 */
@Slf4j
@Component
@Order(1)
public class UserContextFilter implements Filter {
    
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLES_HEADER = "X-User-Roles";
    private static final String USER_PERMISSIONS_HEADER = "X-User-Permissions";
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    
    @Resource
    private IAuthUserService authUserService;
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        
        try {
            UserContext context = buildUserContext(httpRequest);
            UserContextHolder.set(context);
            
            log.debug("用户上下文设置完成: userId={}, username={}, roles={}, permissionCount={}", 
                context.getUserId(), context.getUsername(), context.getRoles(),
                context.getPermissions() != null ? context.getPermissions().size() : 0);
            
            chain.doFilter(request, response);
        } finally {
            UserContextHolder.clear();
        }
    }
    
    /**
     * 构建用户上下文
     * 角色和权限直接从 Gateway 传递的 Header 读取，不查数据库
     */
    private UserContext buildUserContext(HttpServletRequest request) {
        UserContext context = new UserContext();
        
        // 请求信息（无论是否登录都设置）
        context.setClientIp(getClientIp(request));
        context.setUserAgent(request.getHeader("User-Agent"));
        context.setRequestUri(request.getRequestURI());
        context.setRequestMethod(request.getMethod());
        context.setTraceId(request.getHeader(TRACE_ID_HEADER));
        context.setRequestTime(System.currentTimeMillis());
        
        // 解析设备信息
        parseDeviceInfo(context, request.getHeader("User-Agent"));
        
        // 获取用户ID
        String userIdStr = request.getHeader(USER_ID_HEADER);
        if (userIdStr == null || userIdStr.isEmpty() || "-".equals(userIdStr)) {
            return context;
        }
        
        try {
            Long userId = Long.parseLong(userIdStr);
            context.setUserId(userId);
            
            // 从 Header 获取角色（Gateway 已查询并传递）
            String rolesHeader = request.getHeader(USER_ROLES_HEADER);
            if (rolesHeader != null && !rolesHeader.isEmpty()) {
                List<String> roles = Arrays.asList(rolesHeader.split(","));
                context.setRoles(roles);
            } else {
                context.setRoles(Collections.emptyList());
            }
            
            // 从 Header 获取权限（Gateway 已查询并传递，需要 URL 解码）
            String permissionsHeader = request.getHeader(USER_PERMISSIONS_HEADER);
            if (permissionsHeader != null && !permissionsHeader.isEmpty()) {
                try {
                    permissionsHeader = URLDecoder.decode(permissionsHeader, StandardCharsets.UTF_8.name());
                } catch (Exception e) {
                    log.warn("权限解码失败", e);
                }
                List<String> permissions = Arrays.asList(permissionsHeader.split(","));
                context.setPermissions(permissions);
            } else {
                context.setPermissions(Collections.emptyList());
            }
            
            // 只查询用户基本信息（不查角色和权限）
            AuthUserEntity user = authUserService.getById(userId);
            if (user != null) {
                context.setUsername(user.getUsername());
                context.setNickname(user.getNickname());
                context.setRealName(user.getRealName());
                context.setAvatar(user.getAvatar());
                context.setPhone(user.getPhone());
                context.setEmail(user.getEmail());
                context.setGender(user.getGender());
                context.setUserType(user.getUserType());
                context.setLoginTime(user.getLastLoginTime());
                context.setLoginIp(user.getLastLoginIp());
            }
            
        } catch (NumberFormatException e) {
            log.warn("无效的用户ID: {}", userIdStr);
        } catch (Exception e) {
            log.error("构建用户上下文失败", e);
        }
        
        return context;
    }
    
    /**
     * 获取客户端真实IP
     */
    private String getClientIp(HttpServletRequest request) {
        String[] headerNames = {
            "X-Forwarded-For", 
            "X-Real-IP", 
            "Proxy-Client-IP", 
            "WL-Proxy-Client-IP",
            "HTTP_CLIENT_IP",
            "HTTP_X_FORWARDED_FOR"
        };
        
        for (String headerName : headerNames) {
            String ip = request.getHeader(headerName);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For 可能包含多个IP，取第一个
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }
        return request.getRemoteAddr();
    }
    
    /**
     * 解析设备信息
     */
    private void parseDeviceInfo(UserContext context, String userAgent) {
        if (userAgent == null || userAgent.isEmpty()) {
            context.setDeviceType("unknown");
            context.setBrowser("unknown");
            context.setOs("unknown");
            return;
        }
        
        String ua = userAgent.toLowerCase();
        
        // 设备类型
        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone") || ua.contains("ipad")) {
            context.setDeviceType("mobile");
        } else {
            context.setDeviceType("pc");
        }
        
        // 浏览器
        if (ua.contains("edg")) {
            context.setBrowser("Edge");
        } else if (ua.contains("chrome")) {
            context.setBrowser("Chrome");
        } else if (ua.contains("firefox")) {
            context.setBrowser("Firefox");
        } else if (ua.contains("safari")) {
            context.setBrowser("Safari");
        } else if (ua.contains("opera") || ua.contains("opr")) {
            context.setBrowser("Opera");
        } else if (ua.contains("msie") || ua.contains("trident")) {
            context.setBrowser("IE");
        } else {
            context.setBrowser("Other");
        }
        
        // 操作系统
        if (ua.contains("windows")) {
            context.setOs("Windows");
        } else if (ua.contains("mac os")) {
            context.setOs("MacOS");
        } else if (ua.contains("linux")) {
            context.setOs("Linux");
        } else if (ua.contains("android")) {
            context.setOs("Android");
        } else if (ua.contains("iphone") || ua.contains("ipad")) {
            context.setOs("iOS");
        } else {
            context.setOs("Other");
        }
    }
}
