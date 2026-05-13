package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.botter.auth.annotation.OperationLog;
import com.botter.auth.context.UserContextHolder;
import com.botter.auth.dto.AuthMenuDTO;
import com.botter.auth.service.IAuthMenuService;
import com.botter.auth.service.IAuthRoleMenuService;
import com.botter.auth.vo.MenuTreeVO;
import com.botter.common.entity.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/menu")
public class AuthMenuController {

    @Resource
    private IAuthMenuService authMenuService;

    @Resource
    private IAuthRoleMenuService authRoleMenuService;

    @OperationLog(value = "获取用户菜单", module = "菜单管理")
    @SaCheckLogin
    @GetMapping("/getUserMenuTree")
    public Result<List<MenuTreeVO>> getUserMenuTree() {
        try {
            Long userId = StpUtil.getLoginIdAsLong();
            return Result.success(authMenuService.getMenuTreeByUserId(userId));
        } catch (Exception e) {
            log.error("获取用户菜单失败", e);
            return Result.fail("获取菜单失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "获取全部菜单", module = "菜单管理")
    @SaCheckLogin
    @GetMapping("/getAllMenuTree")
    public Result<List<MenuTreeVO>> getAllMenuTree() {
        if (!hasMenuViewPermission()) {
            return Result.fail(403, "无权限访问菜单数据");
        }

        try {
            return Result.success(authMenuService.getAllMenuTree());
        } catch (Exception e) {
            log.error("获取全部菜单失败", e);
            return Result.fail("获取菜单失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "查询菜单角色", module = "菜单管理")
    @SaCheckLogin
    @GetMapping("/{menuId}/roles")
    public Result<List<Long>> getMenuRoleIds(@PathVariable Long menuId) {
        if (!hasMenuViewPermission()) {
            return Result.fail(403, "无权限查看菜单角色配置");
        }

        return Result.success(authRoleMenuService.getRoleIdsByMenuId(menuId));
    }

    @OperationLog(value = "更新菜单角色", module = "菜单管理")
    @SaCheckLogin
    @PutMapping("/{menuId}/roles")
    public Result<Boolean> updateMenuRoles(@PathVariable Long menuId, @RequestBody List<Long> roleIds) {
        if (!hasMenuEditPermission()) {
            return Result.fail(403, "无权限修改菜单角色配置");
        }

        authRoleMenuService.deleteByMenuId(menuId);
        if (roleIds == null || roleIds.isEmpty()) {
            return Result.success(true);
        }

        String operator = UserContextHolder.getUsername();
        boolean success = authRoleMenuService.saveRoleMenus(menuId, roleIds, operator != null ? operator : "system");
        return success ? Result.success(true) : Result.fail("更新菜单角色配置失败");
    }

    @OperationLog(value = "新增菜单", module = "菜单管理")
    @SaCheckLogin
    @PostMapping("/add")
    public Result<Boolean> addMenu(@RequestBody AuthMenuDTO menuDTO) {
        if (!hasMenuEditPermission()) {
            return Result.fail(403, "无权限新增菜单");
        }

        try {
            if (menuDTO.getMenuName() == null || menuDTO.getMenuName().isEmpty()) {
                return Result.fail("菜单名称不能为空");
            }
            if (menuDTO.getMenuCodeUni() == null || menuDTO.getMenuCodeUni().isEmpty()) {
                return Result.fail("菜单编码不能为空");
            }

            boolean success = authMenuService.saveMenuWithRoles(menuDTO);
            return success ? Result.success(true) : Result.fail("新增菜单失败");
        } catch (Exception e) {
            log.error("新增菜单失败", e);
            return Result.fail("新增菜单失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "更新菜单", module = "菜单管理")
    @SaCheckLogin
    @PostMapping("/update")
    public Result<Boolean> updateMenu(@RequestBody AuthMenuDTO menuDTO) {
        if (!hasMenuEditPermission()) {
            return Result.fail(403, "无权限修改菜单");
        }

        try {
            if (menuDTO.getId() == null) {
                return Result.fail("菜单ID不能为空");
            }

            boolean success = authMenuService.updateMenuWithRoles(menuDTO);
            return success ? Result.success(true) : Result.fail("更新菜单失败");
        } catch (Exception e) {
            log.error("更新菜单失败", e);
            return Result.fail("更新菜单失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "删除菜单", module = "菜单管理")
    @SaCheckLogin
    @PostMapping("/delete/{menuId}")
    public Result<Boolean> deleteMenu(@PathVariable Long menuId) {
        if (!hasMenuEditPermission()) {
            return Result.fail(403, "无权限删除菜单");
        }

        try {
            boolean success = authMenuService.deleteMenu(menuId);
            return success ? Result.success(true) : Result.fail("删除菜单失败");
        } catch (Exception e) {
            log.error("删除菜单失败", e);
            return Result.fail("删除菜单失败: " + e.getMessage());
        }
    }

    private boolean hasMenuViewPermission() {
        return StpUtil.hasPermission("system:menu:view")
                || hasAdminRole();
    }

    private boolean hasMenuEditPermission() {
        return StpUtil.hasPermission("system:menu:edit")
                || hasAdminRole();
    }

    private boolean hasAdminRole() {
        return StpUtil.hasRole("root")
                || StpUtil.hasRole("admin")
                || StpUtil.hasRole("system_admin")
                || UserContextHolder.isAdmin();
    }
}
