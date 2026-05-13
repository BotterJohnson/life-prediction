package com.botter.auth.converter;

import com.botter.auth.dto.AuthRoleDTO;
import com.botter.auth.entity.AuthRoleEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 角色DTO与Entity转换器
 *
 * @author Botter
 * @since 1.0
 */
@Mapper
public interface AuthRoleDtoToEntityConverter {

    AuthRoleDtoToEntityConverter INSTANCE = Mappers.getMapper(AuthRoleDtoToEntityConverter.class);

    /**
     * DTO转Entity
     */
    AuthRoleEntity dtoToEntity(AuthRoleDTO dto);

    /**
     * Entity转DTO
     */
    AuthRoleDTO entityToDto(AuthRoleEntity entity);

    /**
     * DTO列表转Entity列表
     */
    List<AuthRoleEntity> dtoListToEntityList(List<AuthRoleDTO> dtoList);

    /**
     * Entity列表转DTO列表
     */
    List<AuthRoleDTO> entityListToDtoList(List<AuthRoleEntity> entityList);
}
