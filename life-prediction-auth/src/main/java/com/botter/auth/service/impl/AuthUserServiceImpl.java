package com.botter.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.botter.auth.entity.AuthRoleEntity;
import com.botter.auth.entity.AuthUserEntity;
import com.botter.auth.enums.RoleEnum;
import com.botter.auth.mapper.AuthUserMapper;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.service.IAuthUserRoleService;
import com.botter.auth.service.IAuthUserService;
import com.botter.auth.service.ISysLoginLogService;
import com.botter.common.utils.DButils;
import com.botter.common.utils.RequestUtils;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 用户表 服务层实现。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Slf4j
@Service
public class AuthUserServiceImpl extends ServiceImpl<AuthUserMapper, AuthUserEntity> implements IAuthUserService {

    @Resource
    private IAuthRoleService authRoleService;

    @Resource
    private IAuthUserRoleService authUserRoleService;

    @Resource
    private ISysLoginLogService loginLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean register(AuthUserEntity authUser) {
        // 1. 校验用户名是否已存在
        if (existsByUsername(authUser.getUsername())) {
            log.warn("注册失败：用户名已存在 - {}", authUser.getUsername());
            throw new IllegalArgumentException("用户名已存在");
        }
        // 2. 校验手机号是否已存在（如果提供了手机号）
        if (authUser.getPhone() != null && existsByPhone(authUser.getPhone())) {
            log.warn("注册失败：手机号已注册 - {}", authUser.getPhone());
            throw new IllegalArgumentException("手机号已注册");
        }
        // 3. 密码加密（使用 BCrypt）
        String rawPassword = authUser.getPassword();
        String encryptedPassword = BCrypt.hashpw(rawPassword);
        authUser.setPassword(encryptedPassword);
        // 4. 设置注册 IP
        String clientIp = RequestUtils.getClientIp();
        authUser.setRegisterIp(clientIp);
        log.debug("注册用户 IP: {}", clientIp);
        authUser.setId(DButils.nextId());
        // 5. 设置设备类型到扩展字段（如果能获取到）
        String deviceInfo = RequestUtils.getDeviceInfo();
        if (!"unknown/unknown/unknown".equalsIgnoreCase(deviceInfo)) {
            // 将设备信息存入扩展 JSON 字段
            String extendJson = String.format("{\"deviceType\":\"%s\",\"os\":\"%s\",\"browser\":\"%s\",\"userAgent\":\"%s\"}",
                    RequestUtils.getDeviceType(),
                    RequestUtils.getOS(),
                    RequestUtils.getBrowser(),
                    RequestUtils.getUserAgent());
            authUser.setExtendJson(extendJson);
            log.debug("注册设备信息: {}", deviceInfo);
        }
        // 6. 设置默认值
        authUser.setStatus(1);           // 默认正常状态
        authUser.setDeleted(0);          // 未删除
        authUser.setLoginCount(0);       // 登录次数初始化为 0
        // 如果没有设置用户类型，默认为普通用户
        if (authUser.getUserType() == null || authUser.getUserType().isEmpty()) {
            authUser.setUserType(RoleEnum.NORMAL_USER.getCode());
        }
        // 如果没有设置昵称，默认使用用户名
        if (authUser.getNickname() == null || authUser.getNickname().isEmpty()) {
            authUser.setNickname(authUser.getUsername());
        }
        authUser.setId(DButils.nextId());
        // 7. 保存用户
        boolean success = save(authUser);
        if (!success) {
            log.error("用户注册失败: username={}", authUser.getUsername());
            return false;
        }

        // 8. 分配默认角色（普通用户）
        try {
            assignDefaultRole(authUser.getId());
            log.info("用户注册成功: username={}, ip={}, device={}",
                    authUser.getUsername(), clientIp, deviceInfo);
            // 记录注册日志
            loginLogService.recordRegisterLog(authUser.getId(), authUser.getUsername(), true, "注册成功");
        } catch (Exception e) {
            log.error("分配默认角色失败: username={}, error={}", authUser.getUsername(), e.getMessage());
            // 记录注册失败日志
            loginLogService.recordRegisterLog(authUser.getId(), authUser.getUsername(), false, "分配默认角色失败: " + e.getMessage());
            throw new RuntimeException("分配默认角色失败", e);
        }

        return true;
    }

    /**
     * 为用户分配默认角色（普通用户）
     *
     * @param userId 用户ID
     */
    private void assignDefaultRole(Long userId) {
        // 获取普通用户角色
        AuthRoleEntity normalUserRole = authRoleService.getByRoleCode(RoleEnum.NORMAL_USER.getCode());
        if (normalUserRole == null) {
            log.warn("默认角色[{}]不存在，请先在数据库中初始化角色数据", RoleEnum.NORMAL_USER.getCode());
            // 如果角色不存在，可以选择跳过或抛出异常
            return;
        }
        // 创建用户角色关联
        boolean success = authUserRoleService.assignRole(userId, normalUserRole.getId());
        if (!success) {
            throw new RuntimeException("创建用户角色关联失败");
        }
        log.info("为用户分配默认角色成功: userId={}, roleCode={}", userId, RoleEnum.NORMAL_USER.getCode());
    }

    /**
     * 用户登录逻辑
     */
    @Override
    public Boolean login(AuthUserEntity authUser) {
        try {
            var existingUser = getUserByEntity(authUser);
            if (existingUser == null) {
                log.warn("用户登录失败：用户不存在 - username: {}", authUser.getUsername());
                // 记录登录失败日志
                loginLogService.recordLoginLog(null, authUser.getUsername(), "password", false, "用户不存在");
                return false;
            }
            // 验证密码是否正确
            if (!BCrypt.checkpw(authUser.getPassword(), existingUser.getPassword())) {
                log.warn("用户登录失败：密码错误 - username: {}", existingUser.getUsername());
                // 记录登录失败日志
                loginLogService.recordLoginLog(existingUser.getId(), existingUser.getUsername(), "password", false, "密码错误");
                return false;
            }
            //验证通过
            var user = findByAuthUserEntity(existingUser);
            user.setLastLoginTime(new Date());
            user.setLastLoginIp(RequestUtils.getClientIp());
            user.setLoginCount(user.getLoginCount() + 1);
            updateById(user);
            StpUtil.login(existingUser.getId());
            // 记录登录成功日志
            loginLogService.recordLoginLog(existingUser.getId(), existingUser.getUsername(), "password", true, "登录成功");
        } catch (Exception e) {
            // 记录登录异常日志
            loginLogService.recordLoginLog(null, authUser.getUsername(), "password", false, "登录异常: " + e.getMessage());
            throw new RuntimeException(e);
        }

        return true;
    }

    /**
     * 检查用户是否已登录
     */
    @Override
    public boolean checkLogin(String loginId) {
        return StpUtil.isLogin(loginId);
    }

    private AuthUserEntity getUserByEntity(AuthUserEntity entity) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(AuthUserEntity.class);

        if (entity.getUsername() != null && !entity.getUsername().isEmpty()) {
            queryWrapper.where(AuthUserEntity::getUsername).eq(entity.getUsername());
        }

        if (entity.getPhone() != null && !entity.getPhone().isEmpty()) {
            queryWrapper.where(AuthUserEntity::getPhone).eq(entity.getPhone());
        }

        if (entity.getEmail() != null && !entity.getEmail().isEmpty()) {
            queryWrapper.where(AuthUserEntity::getEmail).eq(entity.getEmail());
        }

        return this.getOne(queryWrapper);
    }

    /**
     * 检查用户名是否已存在
     */
    private boolean existsByUsername(String username) {
        return count(QueryWrapper.create()
                .from(AuthUserEntity.class)
                .where("username = ?", username)
        ) > 0;
    }

    /**
     * 检查手机号是否已存在
     */
    private boolean existsByPhone(String phone) {
        return count(QueryWrapper.create()
                .from(AuthUserEntity.class)
                .where("phone = ?", phone)
        ) > 0;
    }

    /**
     * 根据Entity查找数据
     */
    @Override
    public AuthUserEntity findByAuthUserEntity(AuthUserEntity authUserEntity) {
        authUserEntity.setDeleted(0);
        authUserEntity.setStatus(1);
        return this.getMapper().selectOneByEntityId(authUserEntity);
    }

    @Override
    public boolean removeBatch(List<AuthUserEntity> authUserList) {
        authUserList.forEach(
                authUser -> {
                    authUser.setDeleted(1);
                }
        );
        return updateBatch(authUserList);
    }

    @Override
    public List<AuthUserEntity> selectListByCondition(AuthUserEntity authUser) {
        QueryWrapper wrapper = QueryWrapper.create()
                .from(AuthUserEntity.class)
                .where("deleted = 0");

        // 动态条件
        if (authUser != null) {
            if (authUser.getUsername() != null && !authUser.getUsername().isEmpty()) {
                wrapper.and("username LIKE ?", "%" + authUser.getUsername() + "%");
            }
            if (authUser.getNickname() != null && !authUser.getNickname().isEmpty()) {
                wrapper.and("nickname LIKE ?", "%" + authUser.getNickname() + "%");
            }
            if (authUser.getEmail() != null && !authUser.getEmail().isEmpty()) {
                wrapper.and("email LIKE ?", "%" + authUser.getEmail() + "%");
            }
            if (authUser.getPhone() != null && !authUser.getPhone().isEmpty()) {
                wrapper.and("phone LIKE ?", "%" + authUser.getPhone() + "%");
            }
            if (authUser.getStatus() != null) {
                wrapper.and("status = ?", authUser.getStatus());
            }
        }

        wrapper.orderBy("create_time", false);
        return list(wrapper);
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        AuthUserEntity user = getById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("原密码错误");
        }
        AuthUserEntity update = new AuthUserEntity();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(newPassword));
        return updateById(update);
    }

    @Override
    public boolean resetPassword(Long userId, String newPassword) {
        AuthUserEntity user = getById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        AuthUserEntity update = new AuthUserEntity();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(newPassword));
        return updateById(update);
    }
}