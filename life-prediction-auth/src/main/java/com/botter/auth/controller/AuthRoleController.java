package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.alibaba.fastjson2.JSON;
import com.alibaba.nacos.shaded.com.google.common.base.Preconditions;
import com.botter.auth.annotation.OperationLog;
import com.botter.auth.dto.AuthRoleDTO;
import com.botter.auth.entity.AuthRoleEntity;
import com.botter.auth.service.IAuthRolePermissionService;
import com.botter.auth.service.IAuthRoleService;
import com.botter.common.entity.Result;
import com.mybatisflex.core.paginate.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serializable;
import java.util.List;

/**
 * 角色管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/role")
public class AuthRoleController {

    @Resource
    private IAuthRoleService authRoleService;

    @Resource
    private IAuthRolePermissionService authRolePermissionService;

    @OperationLog(value = "添加角色", module = "角色管理")
    @SaCheckPermission("system:role:create")
    @PostMapping("/add")
    public Result<Boolean> save(@RequestBody AuthRoleDTO authRoleDTO) {
        try {
            Preconditions.checkNotNull(authRoleDTO.getRoleCode(), "角色编码不能为空");
            Preconditions.checkNotNull(authRoleDTO.getRoleName(), "角色名称不能为空");
        } catch (Exception e) {
            log.error("AuthRoleController.add.dto={}", JSON.toJSONString(authRoleDTO), e);
            return Result.fail(e.getMessage());
        }

        try {
            boolean success = authRoleService.saveRoleWithPermissions(authRoleDTO);
            return success ? Result.success(true) : Result.fail("添加角色失败");
        } catch (Exception e) {
            log.error("添加角色失败", e);
            return Result.fail("添加角色失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "删除角色", module = "角色管理")
    @SaCheckPermission("system:role:delete")
    @DeleteMapping("/remove/{id}")
    public Result<Boolean> remove(@PathVariable Serializable id) {
        try {
            boolean success = authRoleService.removeById(id);
            return success ? Result.success(true) : Result.fail("删除角色失败");
        } catch (Exception e) {
            log.error("删除角色失败: id={}", id, e);
            return Result.fail("删除角色失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "更新角色", module = "角色管理")
    @SaCheckPermission("system:role:edit")
    @PutMapping("/update")
    public Result<Boolean> update(@RequestBody AuthRoleDTO authRoleDTO) {
        try {
            Preconditions.checkNotNull(authRoleDTO.getId(), "角色ID不能为空");
            Preconditions.checkNotNull(authRoleDTO.getRoleCode(), "角色编码不能为空");
            Preconditions.checkNotNull(authRoleDTO.getRoleName(), "角色名称不能为空");
        } catch (Exception e) {
            log.error("AuthRoleController.update.dto={}", JSON.toJSONString(authRoleDTO), e);
            return Result.fail(e.getMessage());
        }

        try {
            boolean success = authRoleService.updateRoleWithPermissions(authRoleDTO);
            return success ? Result.success(true) : Result.fail("更新角色失败");
        } catch (Exception e) {
            log.error("更新角色失败", e);
            return Result.fail("更新角色失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "查询角色列表", module = "角色管理")
    @SaCheckPermission("system:role:view")
    @GetMapping("/list")
    public Result<List<AuthRoleEntity>> list() {
        return Result.success(authRoleService.list());
    }

    @OperationLog(value = "查询角色详情", module = "角色管理")
    @SaCheckPermission("system:role:view")
    @GetMapping("/getInfo/{id}")
    public Result<AuthRoleEntity> getInfo(@PathVariable Serializable id) {
        return Result.success(authRoleService.getById(id));
    }

    @OperationLog(value = "分页查询角色", module = "角色管理")
    @SaCheckPermission("system:role:view")
    @GetMapping("/page")
    public Result<Page<AuthRoleEntity>> page(Page<AuthRoleEntity> page) {
        return Result.success(authRoleService.page(page));
    }

    @OperationLog(value = "查询角色权限", module = "角色管理")
    @SaCheckPermission("system:role:assign")
    @GetMapping("/{roleId}/permissions")
    public Result<List<Long>> getRolePermissionIds(@PathVariable Long roleId) {
        return Result.success(authRolePermissionService.getPermissionIdsByRoleId(roleId));
    }

    @OperationLog(value = "更新角色权限", module = "角色管理")
    @SaCheckPermission("system:role:assign")
    @PutMapping("/{roleId}/permissions")
    public Result<Boolean> updateRolePermissions(@PathVariable Long roleId, @RequestBody List<Long> permissionIds) {
        AuthRoleEntity role = authRoleService.getById(roleId);
        if (role == null) {
            return Result.fail("角色不存在");
        }

        authRolePermissionService.deleteByRoleId(roleId);
        if (permissionIds == null || permissionIds.isEmpty()) {
            return Result.success(true);
        }

        boolean success = authRolePermissionService.saveRolePermissions(roleId, permissionIds);
        return success ? Result.success(true) : Result.fail("更新角色权限失败");
    }
}
