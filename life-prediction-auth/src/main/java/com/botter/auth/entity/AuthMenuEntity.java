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
 * 实体类。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Table(value = "auth_menu")
public class AuthMenuEntity {

    /**
     * 主键id
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 父菜单id，0为顶级id
     */
    @Column(value = "parent_id")
    private Long parentId;

    /**
     * 动态菜单名称
     */
    @Column(value = "menu_name")
    private String menuName;

    /**
     * 动态菜单编码
     */
    @Column(value = "menu_code_uni")
    private String menuCodeUni;

    /**
     * 类型
     */
    @Column(value = "type")
    private Object type;

    /**
     * 路径
     */
    @Column(value = "path")
    private String path;

    /**
     * 排序权重
     */
    @Column(value = "sort_level")
    private Integer sortLevel;

    /**
     * icon
     */
    @Column(value = "icon")
    private String icon;

    /**
     * 是否显示0不显示，1显示
     */
    @Column(value = "visible")
    private Integer visible;

    /**
     * 0禁用，1正常，2维护
     */
    @Column(value = "status")
    private Integer status;

    /**
     * 创建人
     */
    @Column(value = "created_by")
    private String createdBy;

    /**
     * 创建时间
     */
    @Column(value = "created_at")
    private Date createdAt;

    /**
     * 更新人
     */
    @Column(value = "updated_by")
    private String updatedBy;

    @Column(value = "updated_at")
    private String updatedAt;

    @Column(value = "translate_en")
    private String translateEn;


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

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public String getMenuCodeUni() {
        return menuCodeUni;
    }

    public void setMenuCodeUni(String menuCodeUni) {
        this.menuCodeUni = menuCodeUni;
    }

    public Object getType() {
        return type;
    }

    public void setType(Object type) {
        this.type = type;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Integer getSortLevel() {
        return sortLevel;
    }

    public void setSortLevel(Integer sortLevel) {
        this.sortLevel = sortLevel;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getTranslateEn() {
        return translateEn;
    }

    public void setTranslateEn(String translateEn) {
        this.translateEn = translateEn;
    }
}
