package com.botter.auth.vo;

import lombok.Data;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用户角色权限信息VO
 * <p>
 * 用于对外提供当前登录用户的角色和权限信息，供其他微服务调用。
 * 该VO包含用户基本信息、角色编码列表和权限编码列表。
 * </p>
 *
 * <h3>使用场景：</h3>
 * <ul>
 *   <li>前端获取当前用户权限进行菜单/按钮权限控制</li>
 *   <li>其他微服务通过Feign调用获取用户权限信息</li>
 *   <li>网关层进行权限校验</li>
 * </ul>
 *
 * <h3>接口路径：</h3>
 * <pre>GET /user/getCurrentUserRolePermission</pre>
 *
 * <h3>响应示例：</h3>
 * <pre>
 * {
 *   "userId": 123456789,
 *   "username": "testuser",
 *   "nickname": "测试用户",
 *   "roles": ["normal_user", "vip_user"],
 *   "permissions": ["system:user:view", "system:role:view"]
 * }
 * </pre>
 *
 * @author Botter
 * @version 1.1
 * @since 1.0
 * @see com.botter.auth.controller.AuthUserController#getCurrentUserRolePermission()
 */
@Data
public class UserRolePermissionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     * <p>用户的唯一标识，对应 auth_user 表的主键</p>
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /**
     * 用户名
     * <p>用户登录账号，唯一标识</p>
     */
    private String username;

    /**
     * 昵称
     * <p>用户显示名称，可为空</p>
     */
    private String nickname;

    /**
     * 真实姓名
     * <p>用户真实姓名，可为空</p>
     */
    private String realName;

    /**
     * 邮箱
     * <p>用户邮箱地址，可为空</p>
     */
    private String email;

    /**
     * 手机号
     * <p>用户手机号码，可为空</p>
     */
    private String phone;

    /**
     * 头像URL
     * <p>用户头像图片地址，可为空</p>
     */
    private String avatar;

    /**
     * 性别
     * <p>0-未知,1-男,2-女</p>
     */
    private Integer gender;

    /**
     * 生日
     * <p>用户生日，可为空</p>
     */
    private java.util.Date birthday;

    /**
     * 备注
     * <p>用户个人简介或备注信息，可为空</p>
     */
    private String remark;

    /**
     * 角色编码列表
     * <p>
     * 用户所拥有的角色编码集合，如：["root", "normal_user"]
     * </p>
     * <ul>
     *   <li>root - 超级管理员</li>
     *   <li>system_admin - 系统管理员</li>
     *   <li>normal_user - 普通用户</li>
     *   <li>vip_user - VIP用户</li>
     *   <li>doctor - 医生</li>
     * </ul>
     */
    private List<String> roles;

    /**
     * 权限编码列表
     * <p>
     * 用户所拥有的权限编码集合，如：["system:user:view", "system:role:view"]
     * </p>
     * <p>权限编码格式：{模块}:{资源}:{操作}</p>
     * <ul>
     *   <li>system:user:view - 查看用户</li>
     *   <li>system:user:create - 创建用户</li>
     *   <li>system:user:edit - 编辑用户</li>
     *   <li>system:user:delete - 删除用户</li>
     *   <li>system:role:view - 查看角色</li>
     *   <li>system:role:create - 创建角色</li>
     *   <li>system:role:edit - 编辑角色</li>
     *   <li>system:role:delete - 删除角色</li>
     *   <li>system:role:assign - 分配权限</li>
     * </ul>
     */
    private List<String> permissions;
}
