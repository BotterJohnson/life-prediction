package com.botter.auth.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;

import java.lang.Long;
import java.util.Date;
import java.lang.Object;
import java.lang.String;

/**
 * 用户角色关联表 实体类。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Table(value = "auth_user_role")
public class AuthUserRoleEntity {

    /**
     * ID
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 用户ID
     */
    @Column(value = "user_id")
    private Long userId;

    /**
     * 角色ID
     */
    @Column(value = "role_id")
    private Long roleId;

    /**
     * 授权范围(JSON格式,用于自定义数据权限)
     */
    @Column(value = "grant_scope")
    private String grantScope;

    /**
     * 生效时间
     */
    @Column(value = "effective_time")
    private Date effectiveTime;

    /**
     * 失效时间
     */
    @Column(value = "expire_time")
    private Date expireTime;

    /**
     * 创建人
     */
    @Column(value = "creator")
    private Long creator;

    /**
     * 创建时间
     */
    @Column(value = "create_time")
    private Date createTime;

    /**
     * 扩展json字段
     */
    @Column(value = "extend_json")
    private Object extendJson;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getGrantScope() {
        return grantScope;
    }

    public void setGrantScope(String grantScope) {
        this.grantScope = grantScope;
    }

    public Date getEffectiveTime() {
        return effectiveTime;
    }

    public void setEffectiveTime(Date effectiveTime) {
        this.effectiveTime = effectiveTime;
    }

    public Date getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(Date expireTime) {
        this.expireTime = expireTime;
    }

    public Long getCreator() {
        return creator;
    }

    public void setCreator(Long creator) {
        this.creator = creator;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Object getExtendJson() {
        return extendJson;
    }

    public void setExtendJson(Object extendJson) {
        this.extendJson = extendJson;
    }
}
