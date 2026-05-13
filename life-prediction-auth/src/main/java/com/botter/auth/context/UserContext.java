package com.botter.auth.context;

import lombok.Data;
import java.util.Date;
import java.util.List;

/**
 * 用户上下文信息
 * 
 * @author Botter
 */
@Data
public class UserContext {
    
    // ========== 用户基本信息 ==========
    private Long userId;
    private String username;
    private String nickname;
    private String realName;
    private String avatar;
    private String phone;
    private String email;
    private Integer gender;
    private String userType;
    
    // ========== 角色权限信息 ==========
    private List<String> roles;
    private List<String> permissions;
    
    // ========== 请求信息 ==========
    private String clientIp;
    private String userAgent;
    private String requestUri;
    private String requestMethod;
    private String deviceType;
    private String browser;
    private String os;
    
    // ========== 登录信息 ==========
    private String token;
    private Date loginTime;
    private String loginIp;
    
    // ========== 扩展信息 ==========
    private String traceId;
    private Long requestTime;
    
    /**
     * 是否是管理员
     */
    public boolean isAdmin() {
        return roles != null && roles.stream().anyMatch(role ->
                "admin".equals(role)
                        || "root".equals(role)
                        || role.endsWith("_admin")
        );
    }
    
    /**
     * 是否拥有指定角色
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }
    
    /**
     * 是否拥有指定权限
     */
    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }
    
    /**
     * 是否是移动端
     */
    public boolean isMobile() {
        return "mobile".equalsIgnoreCase(deviceType);
    }
}
