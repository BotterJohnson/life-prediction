package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.alibaba.fastjson2.JSON;
import com.alibaba.nacos.shaded.com.google.common.base.Preconditions;
import com.botter.auth.annotation.OperationLog;
import com.botter.auth.converter.AuthPermissionDtoToEntityConverter;
import com.botter.auth.dto.AuthPermissionDTO;
import com.botter.auth.entity.AuthPermissionEntity;
import com.botter.auth.service.IAuthPermissionService;
import com.botter.common.entity.Result;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.paginate.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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
 * 权限管理 Controller
 */
@RestController
@RequestMapping("/permission")
@Slf4j
public class AuthPermissionController {

    @Autowired
    private IAuthPermissionService authPermissionService;

    @OperationLog(value = "添加权限", module = "权限管理")
    @SaCheckRole("root")
    @PostMapping("/add")
    public Result<Boolean> add(@RequestBody AuthPermissionDTO authPermissionDTO) {
        try {
            Preconditions.checkNotNull(authPermissionDTO.getPermissionCode(), "权限编码不能为空");
            Preconditions.checkNotNull(authPermissionDTO.getPermissionName(), "权限名称不能为空");
            Preconditions.checkNotNull(authPermissionDTO.getPermissionType(), "权限类型不能为空");
        } catch (RuntimeException e) {
            log.info("AuthPermissionController.add.dto={}", JSON.toJSONString(authPermissionDTO));
            return Result.fail(e.getMessage());
        }

        authPermissionDTO.setId(DButils.nextId());
        authPermissionDTO.setStatus(authPermissionDTO.getStatus() != null ? authPermissionDTO.getStatus() : 1);
        authPermissionDTO.setVisible(authPermissionDTO.getVisible() != null ? authPermissionDTO.getVisible() : 1);
        authPermissionDTO.setDeleted(0);

        AuthPermissionEntity entity = AuthPermissionDtoToEntityConverter.INSTANCE.dtoToEntity(authPermissionDTO);
        return Result.success(authPermissionService.save(entity));
    }

    @OperationLog(value = "删除权限", module = "权限管理")
    @SaCheckRole("root")
    @DeleteMapping("/remove/{id}")
    public Result<Boolean> remove(@PathVariable Serializable id) {
        return Result.success(authPermissionService.removeById(id));
    }

    @OperationLog(value = "更新权限", module = "权限管理")
    @SaCheckRole("root")
    @PutMapping("/update")
    public Result<Boolean> update(@RequestBody AuthPermissionDTO authPermissionDTO) {
        try {
            Preconditions.checkNotNull(authPermissionDTO.getId(), "权限ID不能为空");
            Preconditions.checkNotNull(authPermissionDTO.getPermissionCode(), "权限编码不能为空");
            Preconditions.checkNotNull(authPermissionDTO.getPermissionName(), "权限名称不能为空");
            Preconditions.checkNotNull(authPermissionDTO.getPermissionType(), "权限类型不能为空");
        } catch (RuntimeException e) {
            log.info("AuthPermissionController.update.dto={}", JSON.toJSONString(authPermissionDTO));
            return Result.fail(e.getMessage());
        }

        AuthPermissionEntity entity = AuthPermissionDtoToEntityConverter.INSTANCE.dtoToEntity(authPermissionDTO);
        return Result.success(authPermissionService.updateById(entity));
    }

    @OperationLog(value = "查询权限列表", module = "权限管理")
    @SaCheckPermission("system:role:assign")
    @GetMapping("/list")
    public Result<List<AuthPermissionEntity>> list() {
        return Result.success(authPermissionService.list());
    }

    @OperationLog(value = "查询权限详情", module = "权限管理")
    @SaCheckPermission("system:role:assign")
    @GetMapping("/getInfo/{id}")
    public Result<AuthPermissionEntity> getInfo(@PathVariable Serializable id) {
        return Result.success(authPermissionService.getById(id));
    }

    @OperationLog(value = "分页查询权限", module = "权限管理")
    @SaCheckPermission("system:role:assign")
    @GetMapping("/page")
    public Result<Page<AuthPermissionEntity>> page(Page<AuthPermissionEntity> page) {
        return Result.success(authPermissionService.page(page));
    }
}
