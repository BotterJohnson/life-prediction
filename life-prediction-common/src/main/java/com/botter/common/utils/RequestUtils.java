package com.botter.common.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 请求工具类
 * 
 * 用于获取当前请求的 IP、设备类型等信息
 * 
 * @author Botter
 */
public class RequestUtils {

    private static final String UNKNOWN = "unknown";

    /**
     * 获取当前请求对象
     */
    public static HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        return attributes.getRequest();
    }

    /**
     * 获取客户端真实 IP
     * 
     * 优先级：X-Forwarded-For > X-Real-IP > Proxy-Client-IP > WL-Proxy-Client-IP > RemoteAddr
     */
    public static String getClientIp() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        return getClientIp(request);
    }

    /**
     * 从请求中获取客户端真实 IP
     */
    public static String getClientIp(HttpServletRequest request) {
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
            if (isValidIp(ip)) {
                // X-Forwarded-For 可能包含多个 IP，取第一个
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        // 使用直连 IP
        String remoteAddr = request.getRemoteAddr();
        // 处理 IPv6 本地回环地址
        if ("0:0:0:0:0:0:0:1".equals(remoteAddr)) {
            return "127.0.0.1";
        }
        return remoteAddr;
    }

    /**
     * 获取设备类型
     * 
     * 从 User-Agent 解析设备类型
     * 
     * @return 设备类型：PC, Mobile, Tablet, Unknown
     */
    public static String getDeviceType() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        return getDeviceType(request);
    }

    /**
     * 从请求中获取设备类型
     */
    public static String getDeviceType(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isEmpty()) {
            return UNKNOWN;
        }
        
        userAgent = userAgent.toLowerCase();
        
        // 检查是否是移动设备
        if (isMobile(userAgent)) {
            // 检查是否是平板
            if (isTablet(userAgent)) {
                return "Tablet";
            }
            return "Mobile";
        }
        
        return "PC";
    }

    /**
     * 获取操作系统
     */
    public static String getOS() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        return getOS(request);
    }

    /**
     * 从 User-Agent 解析操作系统
     */
    public static String getOS(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isEmpty()) {
            return UNKNOWN;
        }
        
        userAgent = userAgent.toLowerCase();
        
        if (userAgent.contains("windows")) {
            return "Windows";
        } else if (userAgent.contains("mac os") || userAgent.contains("macos")) {
            return "MacOS";
        } else if (userAgent.contains("linux")) {
            if (userAgent.contains("android")) {
                return "Android";
            }
            return "Linux";
        } else if (userAgent.contains("iphone") || userAgent.contains("ipad") || userAgent.contains("ios")) {
            return "iOS";
        } else if (userAgent.contains("android")) {
            return "Android";
        }
        
        return UNKNOWN;
    }

    /**
     * 获取浏览器类型
     */
    public static String getBrowser() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        return getBrowser(request);
    }

    /**
     * 从 User-Agent 解析浏览器类型
     */
    public static String getBrowser(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isEmpty()) {
            return UNKNOWN;
        }
        
        userAgent = userAgent.toLowerCase();
        
        // 注意：检查顺序很重要，因为有些浏览器的 UA 包含多个关键字
        if (userAgent.contains("edg")) {
            return "Edge";
        } else if (userAgent.contains("opr") || userAgent.contains("opera")) {
            return "Opera";
        } else if (userAgent.contains("chrome") && !userAgent.contains("edg")) {
            return "Chrome";
        } else if (userAgent.contains("safari") && !userAgent.contains("chrome")) {
            return "Safari";
        } else if (userAgent.contains("firefox")) {
            return "Firefox";
        } else if (userAgent.contains("msie") || userAgent.contains("trident")) {
            return "IE";
        }
        
        return UNKNOWN;
    }

    /**
     * 获取完整的设备信息
     * 
     * @return 格式：DeviceType/OS/Browser，如 PC/Windows/Chrome
     */
    public static String getDeviceInfo() {
        return getDeviceType() + "/" + getOS() + "/" + getBrowser();
    }

    /**
     * 获取 User-Agent
     */
    public static String getUserAgent() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return UNKNOWN;
        }
        return request.getHeader("User-Agent");
    }

    // ==================== 私有方法 ====================

    private static boolean isValidIp(String ip) {
        return ip != null && !ip.isEmpty() && !UNKNOWN.equalsIgnoreCase(ip);
    }

    private static boolean isMobile(String userAgent) {
        return userAgent.contains("mobile") 
            || userAgent.contains("android") 
            || userAgent.contains("iphone")
            || userAgent.contains("ipod")
            || userAgent.contains("windows phone")
            || userAgent.contains("blackberry");
    }

    private static boolean isTablet(String userAgent) {
        return userAgent.contains("ipad") 
            || (userAgent.contains("android") && !userAgent.contains("mobile"));
    }
}
