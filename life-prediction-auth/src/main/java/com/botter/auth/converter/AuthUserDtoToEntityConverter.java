package com.botter.auth.converter;

import com.botter.auth.dto.AuthUserDTO;
import com.botter.auth.entity.AuthUserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * @ProjectName life-prediction-mics
 * @Author Botter
 * @Create 2025-11-27 14:06
 * @Description 描述信息
 */
@Mapper
public interface AuthUserDtoToEntityConverter {
    AuthUserDtoToEntityConverter INSTANCE = Mappers.getMapper(AuthUserDtoToEntityConverter.class);

    AuthUserEntity dtoToEntity(AuthUserDTO authUserDTO);

    AuthUserDTO entityToDto(AuthUserEntity userEntityList);
    List<AuthUserDTO> entityListToDtoList(List<AuthUserEntity> userEntityList);

    List<AuthUserEntity> dtoListToEntityList(List<AuthUserDTO> authUserDTOList);
}
