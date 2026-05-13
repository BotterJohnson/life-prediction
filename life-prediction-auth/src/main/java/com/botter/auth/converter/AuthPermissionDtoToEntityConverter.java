package com.botter.auth.converter;

import com.botter.auth.dto.AuthPermissionDTO;
import com.botter.auth.entity.AuthPermissionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * @ProjectName life-prediction-mics
 * @Author Botter
 * @Create 2025-11-27 10:44
 * @Description 描述信息
 */
@Mapper
public interface AuthPermissionDtoToEntityConverter {

    AuthPermissionDtoToEntityConverter INSTANCE = Mappers.getMapper(AuthPermissionDtoToEntityConverter.class);

    AuthPermissionEntity dtoToEntity(AuthPermissionDTO authPermissionDTO);
}
