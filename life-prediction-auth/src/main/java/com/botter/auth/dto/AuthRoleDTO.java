package com.botter.auth.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 角色DTO
 *
 * @author Botter
 * @since 1.0
 */
@Data
public class AuthRoleDTO {

    /**
     * 角色ID
     */
    private Long id;

    /**
     * 角色编码(唯一标识)
     */
    private String roleCode;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 角色级别(数字越小权限越高)
     */
    private Integer roleLevel;

    /**
     * 数据权限范围:1-仅本人,2-本部门,3-本部门及子部门,4-全部,5-自定义
     */
    private Integer scopeType;

    /**
     * 状态:0-禁用,1-正常
     */
    private Integer status;

    /**
     * 是否系统内置:0-否,1-是(不可删除)
     */
    private Integer isSystem;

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
     * 权限ID列表（新增/更新角色时必填）
     */
    private List<Long> permissionIds;
}
