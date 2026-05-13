package com.botter.auth.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;

import java.lang.Long;
import java.util.Date;
import java.lang.Object;
import java.lang.String;
import java.lang.Integer;

/**
 * 权限表 实体类。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Table(value = "auth_permission")
public class AuthPermissionEntity {

    /**
     * 权限ID
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 父权限ID(0为顶级)
     */
    @Column(value = "parent_id")
    private Long parentId;

    /**
     * 权限编码
     */
    @Column(value = "permission_code")
    private String permissionCode;

    /**
     * 权限名称
     */
    @Column(value = "permission_name")
    private String permissionName;

    /**
     * 类型:1-目录,2-菜单,3-按钮,4-API
     */
    @Column(value = "permission_type")
    private Integer permissionType;

    /**
     * 路由路径
     */
    @Column(value = "path")
    private String path;

    /**
     * 组件路径
     */
    @Column(value = "component")
    private String component;

    /**
     * 图标
     */
    @Column(value = "icon")
    private String icon;

    /**
     * API接口地址(支持ant匹配)
     */
    @Column(value = "api_url")
    private String apiUrl;

    /**
     * HTTP方法:GET,POST,PUT,DELETE
     */
    @Column(value = "api_method")
    private String apiMethod;

    /**
     * 状态:0-禁用,1-正常
     */
    @Column(value = "status")
    private Integer status;

    /**
     * 是否可见:0-隐藏,1-显示
     */
    @Column(value = "visible")
    private Integer visible;

    /**
     * 排序
     */
    @Column(value = "sort")
    private Integer sort;

    /**
     * 备注
     */
    @Column(value = "remark")
    private String remark;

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
     * 更新人
     */
    @Column(value = "updater")
    private Long updater;

    /**
     * 更新时间
     */
    @Column(value = "update_time")
    private Date updateTime;

    /**
     * 逻辑删除
     */
    @Column(value = "deleted")
    private Integer deleted;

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

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public String getPermissionName() {
        return permissionName;
    }

    public void setPermissionName(String permissionName) {
        this.permissionName = permissionName;
    }

    public Integer getPermissionType() {
        return permissionType;
    }

    public void setPermissionType(Integer permissionType) {
        this.permissionType = permissionType;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getApiMethod() {
        return apiMethod;
    }

    public void setApiMethod(String apiMethod) {
        this.apiMethod = apiMethod;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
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

    public Long getUpdater() {
        return updater;
    }

    public void setUpdater(Long updater) {
        this.updater = updater;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public Object getExtendJson() {
        return extendJson;
    }

    public void setExtendJson(Object extendJson) {
        this.extendJson = extendJson;
    }
}
