package com.botter.auth.mapper;

import com.botter.auth.entity.AuthMenuEntity;
import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AuthMenuMapper extends BaseMapper<AuthMenuEntity> {

    /**
     * 根据角色编码列表查询菜单
     */
    List<AuthMenuEntity> selectMenusByRoleCodes(@Param("roleCodes") List<String> roleCodes);

    /**
     * 查询全部菜单
     */
    List<AuthMenuEntity> selectAllMenus();
}
