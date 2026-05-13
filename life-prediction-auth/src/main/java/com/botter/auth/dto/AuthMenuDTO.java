package com.botter.auth.dto;

import lombok.Data;
import java.util.List;

/**
 * 菜单 DTO
 * 
 * @author Botter
 */
@Data
public class AuthMenuDTO {
    
    private Long id;
    private Long parentId;
    private String menuName;
    private String menuCodeUni;
    private String type;
    private String path;
    private Integer sortLevel;
    private String icon;
    private Integer visible;
    private Integer status;
    
    /**
     * 新增/修改时要关联的角色ID列表
     */
    private List<Long> roleIds;
}
