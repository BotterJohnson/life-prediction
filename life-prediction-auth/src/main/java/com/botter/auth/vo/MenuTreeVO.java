package com.botter.auth.vo;

import lombok.Data;
import java.util.List;

/**
 * 菜单树形结构 VO
 * 
 * @author Botter
 */
@Data
public class MenuTreeVO {
    
    private Long id;
    private Long parentId;
    private String menuName;
    private String menuCode;
    private String type;
    private String path;
    private String icon;
    private Integer sortLevel;
    private Integer visible;
    private Integer status;
    private String translateEn;
    
    /**
     * 子菜单
     */
    private List<MenuTreeVO> children;
}
