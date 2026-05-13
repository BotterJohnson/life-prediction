package com.botter.auth.service;

import com.botter.auth.entity.AuthPermissionEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 权限服务接口
 */
public interface IAuthPermissionService extends IService<AuthPermissionEntity> {

    List<String> getPermissionCodesByIds(List<Long> permissionIds);

    List<String> getPermissionCodesByUserId(Long userId);
}
