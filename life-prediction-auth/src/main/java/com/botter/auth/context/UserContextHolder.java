package com.botter.auth.context;

import java.util.List;

/**
 * 用户上下文持有器 - 基于 ThreadLocal
 * 
 * @author Botter
 */
public class UserContextHolder {
    
    private static final ThreadLocal<UserContext> CONTEXT = new ThreadLocal<>();
    
    public static void set(UserContext context) {
        CONTEXT.set(context);
    }
    
    public static UserContext get() {
        return CONTEXT.get();
    }
    
    // ========== 用户信息快捷方法 ==========
    
    public static Long getUserId() {
        UserContext ctx = get();
        return ctx != null ? ctx.getUserId() : null;
    }
    
    public static String getUsername() {
        UserContext ctx = get();
        return ctx != null ? ctx.getUsername() : null;
    }
    
    public static String getNickname() {
        UserContext ctx = get();
        return ctx != null ? ctx.getNickname() : null;
    }
    
    public static List<String> getRoles() {
        UserContext ctx = get();
        return ctx != null ? ctx.getRoles() : null;
    }
    
    public static List<String> getPermissions() {
        UserContext ctx = get();
        return ctx != null ? ctx.getPermissions() : null;
    }
    
    // ========== 权限判断快捷方法 ==========
    
    public static boolean isAdmin() {
        UserContext ctx = get();
        return ctx != null && ctx.isAdmin();
    }
    
    public static boolean hasRole(String role) {
        UserContext ctx = get();
        return ctx != null && ctx.hasRole(role);
    }
    
    public static boolean hasPermission(String permission) {
        UserContext ctx = get();
        return ctx != null && ctx.hasPermission(permission);
    }
    
    // ========== 请求信息快捷方法 ==========
    
    public static String getClientIp() {
        UserContext ctx = get();
        return ctx != null ? ctx.getClientIp() : null;
    }
    
    public static String getUserAgent() {
        UserContext ctx = get();
        return ctx != null ? ctx.getUserAgent() : null;
    }
    
    public static String getTraceId() {
        UserContext ctx = get();
        return ctx != null ? ctx.getTraceId() : null;
    }
    
    public static boolean isMobile() {
        UserContext ctx = get();
        return ctx != null && ctx.isMobile();
    }
    
    public static void clear() {
        CONTEXT.remove();
    }
}
