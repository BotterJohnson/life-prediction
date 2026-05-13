package com.botter.auth.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用户上下文测试类
 *
 * @author Botter
 */
@DisplayName("用户上下文测试")
class UserContextTest {

    @BeforeEach
    void setUp() {
        // 每个测试前清理上下文
        UserContextHolder.clear();
    }

    @AfterEach
    void tearDown() {
        // 每个测试后清理上下文
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("测试设置和获取用户上下文")
    void testSetAndGetContext() {
        // 准备数据
        UserContext context = new UserContext();
        context.setUserId(1001L);
        context.setUsername("testuser");
        context.setNickname("测试用户");
        context.setRoles(Arrays.asList("admin", "user"));
        context.setPermissions(Arrays.asList("system:menu:add", "system:menu:edit"));
        context.setClientIp("192.168.1.100");

        // 设置上下文
        UserContextHolder.set(context);

        // 验证
        UserContext result = UserContextHolder.get();
        assertNotNull(result);
        assertEquals(1001L, result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("测试用户", result.getNickname());
        assertEquals("192.168.1.100", result.getClientIp());
    }

    @Test
    @DisplayName("测试快捷方法获取用户信息")
    void testQuickMethods() {
        UserContext context = new UserContext();
        context.setUserId(1002L);
        context.setUsername("admin");
        context.setNickname("管理员");
        context.setRoles(Arrays.asList("admin"));
        context.setClientIp("10.0.0.1");

        UserContextHolder.set(context);

        // 测试快捷方法
        assertEquals(1002L, UserContextHolder.getUserId());
        assertEquals("admin", UserContextHolder.getUsername());
        assertEquals("管理员", UserContextHolder.getNickname());
        assertEquals("10.0.0.1", UserContextHolder.getClientIp());
    }

    @Test
    @DisplayName("测试管理员角色判断")
    void testIsAdmin() {
        // 管理员用户
        UserContext adminContext = new UserContext();
        adminContext.setUserId(1L);
        adminContext.setRoles(Arrays.asList("admin", "user"));
        UserContextHolder.set(adminContext);
        
        assertTrue(UserContextHolder.isAdmin());
        assertTrue(adminContext.isAdmin());

        // 普通用户
        UserContext userContext = new UserContext();
        userContext.setUserId(2L);
        userContext.setRoles(Arrays.asList("user"));
        UserContextHolder.set(userContext);
        
        assertFalse(UserContextHolder.isAdmin());
        assertFalse(userContext.isAdmin());
    }

    @Test
    @DisplayName("测试角色判断")
    void testHasRole() {
        UserContext context = new UserContext();
        context.setRoles(Arrays.asList("admin", "editor"));
        UserContextHolder.set(context);

        assertTrue(UserContextHolder.hasRole("admin"));
        assertTrue(UserContextHolder.hasRole("editor"));
        assertFalse(UserContextHolder.hasRole("guest"));
        assertFalse(UserContextHolder.hasRole("superadmin"));
    }

    @Test
    @DisplayName("测试权限判断")
    void testHasPermission() {
        UserContext context = new UserContext();
        context.setPermissions(Arrays.asList("system:menu:add", "system:menu:edit", "system:user:view"));
        UserContextHolder.set(context);

        assertTrue(UserContextHolder.hasPermission("system:menu:add"));
        assertTrue(UserContextHolder.hasPermission("system:menu:edit"));
        assertTrue(UserContextHolder.hasPermission("system:user:view"));
        assertFalse(UserContextHolder.hasPermission("system:user:delete"));
        assertFalse(UserContextHolder.hasPermission("system:role:add"));
    }

    @Test
    @DisplayName("测试移动端判断")
    void testIsMobile() {
        // PC端
        UserContext pcContext = new UserContext();
        pcContext.setDeviceType("pc");
        UserContextHolder.set(pcContext);
        assertFalse(UserContextHolder.isMobile());

        // 移动端
        UserContext mobileContext = new UserContext();
        mobileContext.setDeviceType("mobile");
        UserContextHolder.set(mobileContext);
        assertTrue(UserContextHolder.isMobile());
    }

    @Test
    @DisplayName("测试上下文清理")
    void testClear() {
        UserContext context = new UserContext();
        context.setUserId(999L);
        context.setUsername("willbecleared");
        UserContextHolder.set(context);

        // 验证设置成功
        assertNotNull(UserContextHolder.get());
        assertEquals(999L, UserContextHolder.getUserId());

        // 清理
        UserContextHolder.clear();

        // 验证清理成功
        assertNull(UserContextHolder.get());
        assertNull(UserContextHolder.getUserId());
        assertNull(UserContextHolder.getUsername());
        assertFalse(UserContextHolder.isAdmin());
    }

    @Test
    @DisplayName("测试空上下文时的快捷方法")
    void testNullContext() {
        // 不设置上下文，直接调用快捷方法
        assertNull(UserContextHolder.get());
        assertNull(UserContextHolder.getUserId());
        assertNull(UserContextHolder.getUsername());
        assertNull(UserContextHolder.getNickname());
        assertNull(UserContextHolder.getClientIp());
        assertNull(UserContextHolder.getRoles());
        assertNull(UserContextHolder.getPermissions());
        assertFalse(UserContextHolder.isAdmin());
        assertFalse(UserContextHolder.isMobile());
        assertFalse(UserContextHolder.hasRole("admin"));
        assertFalse(UserContextHolder.hasPermission("any"));
    }

    @Test
    @DisplayName("测试空角色列表时的判断")
    void testEmptyRoles() {
        UserContext context = new UserContext();
        context.setUserId(100L);
        context.setRoles(null);
        UserContextHolder.set(context);

        assertFalse(context.isAdmin());
        assertFalse(context.hasRole("admin"));
        assertFalse(UserContextHolder.isAdmin());
        assertFalse(UserContextHolder.hasRole("user"));
    }

    @Test
    @DisplayName("测试完整用户上下文")
    void testFullContext() {
        UserContext context = new UserContext();
        
        // 用户基本信息
        context.setUserId(1001L);
        context.setUsername("zhangsan");
        context.setNickname("张三");
        context.setRealName("张三丰");
        context.setAvatar("https://example.com/avatar.jpg");
        context.setPhone("13800138000");
        context.setEmail("zhangsan@example.com");
        context.setGender(1);
        context.setUserType("user");
        
        // 角色权限
        context.setRoles(Arrays.asList("user", "vip"));
        context.setPermissions(Arrays.asList("data:view", "report:export"));
        
        // 请求信息
        context.setClientIp("223.104.63.100");
        context.setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0");
        context.setRequestUri("/api/user/info");
        context.setRequestMethod("GET");
        context.setDeviceType("pc");
        context.setBrowser("Chrome");
        context.setOs("Windows");
        
        // 扩展信息
        context.setTraceId("trace-123456");
        context.setRequestTime(System.currentTimeMillis());

        UserContextHolder.set(context);

        // 验证所有字段
        UserContext result = UserContextHolder.get();
        assertEquals(1001L, result.getUserId());
        assertEquals("zhangsan", result.getUsername());
        assertEquals("张三", result.getNickname());
        assertEquals("张三丰", result.getRealName());
        assertEquals("13800138000", result.getPhone());
        assertEquals("zhangsan@example.com", result.getEmail());
        assertEquals(1, result.getGender());
        assertEquals("223.104.63.100", result.getClientIp());
        assertEquals("Chrome", result.getBrowser());
        assertEquals("Windows", result.getOs());
        assertEquals("pc", result.getDeviceType());
        assertEquals("trace-123456", result.getTraceId());
        assertFalse(result.isAdmin());
        assertTrue(result.hasRole("vip"));
        assertTrue(result.hasPermission("data:view"));
    }
}
