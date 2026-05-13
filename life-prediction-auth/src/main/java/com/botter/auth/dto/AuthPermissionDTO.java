package com.botter.auth.dto;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.util.Date;

/**
 * AuthPermissionDTO
 * 这个类主要用于扩展接口传入参数的
 */
@Data
public class AuthPermissionDTO {

    private Long id;
    private Long parentId;

    private String permissionCode;

    private String permissionName;

    private Integer permissionType;

    private String path;

    /**
     * 组件路径
     */
    private String component;

    /**
     * 图标
     */
    private String icon;

    /**
     * API接口地址(支持ant匹配)
     */
    private String apiUrl;

    /**
     * HTTP方法:GET,POST,PUT,DELETE
     */
    private String apiMethod;

    /**
     * 状态:0-禁用,1-正常
     */
    private Integer status;

    /**
     * 是否可见:0-隐藏,1-显示
     */
    private Integer visible;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建人
     */
    private Long creator;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新人
     */
    private Long updater;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 逻辑删除
     */
    private Integer deleted;

    /**
     * 扩展json字段
     */
    private Object extendJson;
}
