package com.botter.auth.controller;

import com.botter.auth.service.IAuthPermissionService;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.vo.UserRolePermissionVO;
import com.botter.common.entity.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内部接口 Controller（供 Gateway 和其他服务调用）
 * 不需要权限校验，但需要内部调用标识
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/internal")
public class InternalAuthController {

    @Resource
    private IAuthRoleService authRoleService;

    @Resource
    private IAuthPermissionService authPermissionService;

    /**
     * 获取用户的角色和权限列表（供 Gateway 调用）
     * 
     * @param userId 用户ID
     * @return 角色和权限信息
     */
    @GetMapping("/getUserRolePermission/{userId}")
    public Result<UserRolePermissionVO> getUserRolePermission(@PathVariable Long userId) {
        try {
            List<String> roles = authRoleService.getRoleCodesByUserId(userId);
            List<String> permissions = authPermissionService.getPermissionCodesByUserId(userId);
            
            UserRolePermissionVO vo = new UserRolePermissionVO();
            vo.setUserId(userId);
            vo.setRoles(roles);
            vo.setPermissions(permissions);
            
            log.debug("内部接口获取用户权限: userId={}, roles={}, permissionCount={}", 
                    userId, roles, permissions.size());
            return Result.success(vo);
        } catch (Exception e) {
            log.error("获取用户权限失败: userId={}", userId, e);
            return Result.fail("获取用户权限失败: " + e.getMessage());
        }
    }
}
