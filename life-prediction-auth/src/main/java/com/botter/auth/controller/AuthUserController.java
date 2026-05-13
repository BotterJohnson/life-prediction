package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.alibaba.fastjson2.JSON;
import com.alibaba.nacos.shaded.com.google.common.base.Preconditions;
import com.botter.auth.annotation.OperationLog;
import com.botter.auth.converter.AuthUserDtoToEntityConverter;
import com.botter.auth.dto.AuthUserDTO;
import com.botter.auth.entity.AuthUserEntity;
import com.botter.auth.service.IAuthPermissionService;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.service.IAuthUserRoleService;
import com.botter.auth.service.IAuthUserService;
import com.botter.auth.entity.AuthRoleEntity;
import com.botter.auth.vo.UserRolePermissionVO;
import com.botter.common.entity.Result;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.repository.query.Param;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户表 控制层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Slf4j
@RestController
@RequestMapping("/user")
public class AuthUserController {

    @Resource
    private IAuthUserService authUserService;

    @Resource
    private IAuthRoleService authRoleService;

    @Resource
    private IAuthPermissionService authPermissionService;

    @Resource
    private IAuthUserRoleService authUserRoleService;

    /**
     * 注册
     * @param authUserDTO 用户信息
     * @return 注册结果
     */
    @OperationLog(value = "用户注册", module = "用户管理", saveParams = false)
    @PostMapping("/register")
    public Result<Boolean> register(@RequestBody AuthUserDTO authUserDTO) {
        try {
            Preconditions.checkNotNull(authUserDTO.getUsername(), "用户名不能为空");
            Preconditions.checkNotNull(authUserDTO.getPassword(), "密码不能为空");
            Preconditions.checkNotNull(authUserDTO.getEmail(), "邮箱不能为空");
        } catch (Exception e) {
            log.error("AuthUserController.register.dto:{}", JSON.toJSONString(authUserDTO), e);
            return Result.fail(e.getMessage());
        }
        authUserDTO.setAvatar("https://img2.woyaogexing.com/2020/04/20/5d3b91cea1b34f768e1495485d1a32d8!400x400.jpeg");
        authUserDTO.setDeleted(0);
        authUserDTO.setStatus(1);
        authUserDTO.setRegisterSource("web");
        var authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
        return Result.success(authUserService.register(authUser));
    }

    /**
     * 登录接口
     * @param authUserDTO 用户信息dto
     * @return Token
     */
    @OperationLog(value = "用户登录", module = "用户管理", saveParams = false)
    @PostMapping("/login")
    public Result<String> login(@RequestBody AuthUserDTO authUserDTO) {
        try {
            Preconditions.checkNotNull(authUserDTO.getPassword(), "密码不能为空");
            Preconditions.checkArgument(authUserDTO.getPassword().length() >= 6, "密码长度必须大于等于6位");
            Preconditions.checkArgument(
                authUserDTO.getUsername() != null || authUserDTO.getPhone() != null || authUserDTO.getEmail() != null,
                "用户名、手机号或邮箱至少有一个不为空"
            );
            if (authUserDTO.getUsername() != null) {
                Preconditions.checkArgument(
                    authUserDTO.getUsername().length() >= 5 && authUserDTO.getUsername().length() <= 128,
                    "用户名长度必须在5-128位之间"
                );
            }
            if (authUserDTO.getPhone() != null) {
                Preconditions.checkArgument(authUserDTO.getPhone().matches("^1[3-9]\\d{9}$"), "手机号格式不正确");
            }
            if (authUserDTO.getEmail() != null) {
                Preconditions.checkArgument(
                    authUserDTO.getEmail().matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"),
                    "邮箱格式不正确"
                );
            }
            Preconditions.checkArgument(
                (authUserDTO.getUsername() != null && authUserDTO.getUsername().length() >= 5 && authUserDTO.getUsername().length() <= 128) ||
                (authUserDTO.getPhone() != null && authUserDTO.getPhone().matches("^1[3-9]\\d{9}$")) ||
                (authUserDTO.getEmail() != null && authUserDTO.getEmail().matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")),
                "用户名、手机号或邮箱格式不正确"
            );
        } catch (Exception e) {
            log.error("AuthUserController.login.dto:{}", JSON.toJSONString(authUserDTO), e);
            return Result.fail(e.getMessage());
        }
        try {
            var authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
            Boolean loginStatus = authUserService.login(authUser);
            if (!loginStatus) {
                return Result.fail("用户名或密码错误");
            }
            return Result.success("登录成功！", StpUtil.getTokenValue());
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 验证用户是否登录
     * @return 登录状态
     */
    @GetMapping("checkLogin")
    public Result<SaTokenInfo> checkLogin() {
        var tokenInfo = StpUtil.getTokenInfo();
        if (!tokenInfo.getIsLogin()) {
            return Result.fail("用户未登录");
        }
        return Result.success(tokenInfo);
    }

    /**
     * 修改当前用户密码
     */
    @OperationLog(value = "修改密码", module = "用户管理", saveParams = false)
    @SaCheckLogin
    @PostMapping("/changePassword")
    public Result<Boolean> changePassword(@RequestBody java.util.Map<String, String> body) {
        try {
            String oldPassword = body.get("oldPassword");
            String newPassword = body.get("newPassword");
            Preconditions.checkNotNull(oldPassword, "原密码不能为空");
            Preconditions.checkNotNull(newPassword, "新密码不能为空");
            Preconditions.checkArgument(newPassword.length() >= 6, "新密码长度不能少于6位");
            Long userId = StpUtil.getLoginIdAsLong();
            return Result.success(authUserService.changePassword(userId, oldPassword, newPassword));
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 管理员重置用户密码
     */
    @OperationLog(value = "重置用户密码", module = "用户管理", saveParams = false)
    @SaCheckPermission("system:user:edit")
    @PostMapping("/resetPassword")
    public Result<Boolean> resetPassword(@RequestBody java.util.Map<String, String> body) {
        try {
            String userId = body.get("userId");
            String newPassword = body.get("newPassword");
            Preconditions.checkNotNull(userId, "userId不能为空");
            Preconditions.checkNotNull(newPassword, "新密码不能为空");
            Preconditions.checkArgument(newPassword.length() >= 6, "新密码长度不能少于6位");
            return Result.success(authUserService.resetPassword(Long.parseLong(userId), newPassword));
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 更新当前用户资料
     * <p>允许用户更新自己的个人资料，不需要管理员权限</p>
     * @param authUserDTO 用户资料信息
     * @return 更新结果
     */
    @OperationLog(value = "更新个人资料", module = "用户管理")
    @SaCheckLogin
    @PostMapping("/updateProfile")
    public Result<Boolean> updateProfile(@RequestBody AuthUserDTO authUserDTO) {
        try {
            // 获取当前登录用户ID
            Long userId = StpUtil.getLoginIdAsLong();
            
            // 创建实体对象
            AuthUserEntity authUser = new AuthUserEntity();
            authUser.setId(userId);
            
            // 只允许更新以下字段
            if (authUserDTO.getNickname() != null) {
                Preconditions.checkArgument(!authUserDTO.getNickname().trim().isEmpty(), "昵称不能为空");
                authUser.setNickname(authUserDTO.getNickname());
            }
            if (authUserDTO.getRealName() != null) {
                authUser.setRealName(authUserDTO.getRealName());
            }
            if (authUserDTO.getEmail() != null) {
                if (!authUserDTO.getEmail().isEmpty()) {
                    Preconditions.checkArgument(
                        authUserDTO.getEmail().matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"),
                        "邮箱格式不正确"
                    );
                }
                authUser.setEmail(authUserDTO.getEmail());
            }
            if (authUserDTO.getPhone() != null) {
                if (!authUserDTO.getPhone().isEmpty()) {
                    Preconditions.checkArgument(
                        authUserDTO.getPhone().matches("^1[3-9]\\d{9}$"),
                        "手机号格式不正确"
                    );
                }
                authUser.setPhone(authUserDTO.getPhone());
            }
            if (authUserDTO.getGender() != null) {
                Preconditions.checkArgument(
                    authUserDTO.getGender() >= 0 && authUserDTO.getGender() <= 2,
                    "性别值必须为0-未知,1-男,2-女"
                );
                authUser.setGender(authUserDTO.getGender());
            }
            if (authUserDTO.getBirthday() != null) {
                authUser.setBirthday(authUserDTO.getBirthday());
            }
            if (authUserDTO.getAvatar() != null) {
                authUser.setAvatar(authUserDTO.getAvatar());
            }
            if (authUserDTO.getRemark() != null) {
                authUser.setRemark(authUserDTO.getRemark());
            }
            
            // 更新用户信息
            if (authUserService.updateById(authUser)) {
                return Result.success(true);
            } else {
                return Result.fail("更新失败");
            }
        } catch (Exception e) {
            log.error("更新个人资料失败", e);
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 更新用户信息
     * @param authUserDTO 用户信息
     * @return 更新结果
     */
    @OperationLog(value = "更新用户信息", module = "用户管理")
    @SaCheckPermission("system:user:edit")
    @PostMapping("/update")
    public Result<Boolean> update(@RequestBody AuthUserDTO authUserDTO) {
        AuthUserEntity authUser = null;
        try {
            authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
            Preconditions.checkNotNull(authUser.getId(), "userId不能为空");
        } catch (Exception e) {
            log.error("AuthUserController.update.dto:{}", JSON.toJSONString(authUserDTO), e);
            return Result.fail(e.getMessage());
        }
        if (authUserService.updateById(authUser)) {
            return Result.success(true);
        } else {
            return Result.fail("更新失败");
        }
    }

    /**
     * 批量更新用户信息
     * @param authUserDTOList 用户列表
     * @return 更新结果
     */
    @OperationLog(value = "批量更新用户信息", module = "用户管理")
    @SaCheckPermission("system:user:edit")
    @PostMapping("/updateBatch")
    public Result<Boolean> updateBatch(@RequestBody List<AuthUserDTO> authUserDTOList) {
        List<AuthUserEntity> authUserList;
        try {
            authUserList = AuthUserDtoToEntityConverter.INSTANCE.dtoListToEntityList(authUserDTOList);
            authUserList = authUserList.stream().filter(authUser -> authUser.getId() != null).toList();
            if (authUserList.isEmpty()) {
                return Result.fail("请传入要更新的用户信息或者传入的列表中userId都为空");
            }
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
        if (authUserService.updateBatch(authUserList)) {
            return Result.success(true);
        }
        return Result.success();
    }

    /**
     * 删除单个用户信息
     * @param authUserDTO 用户信息
     * @return 删除结果
     */
    @OperationLog(value = "删除用户", module = "用户管理")
    @SaCheckPermission("system:user:delete")
    @PostMapping("/delete")
    public Result<Boolean> delete(@RequestBody AuthUserDTO authUserDTO) {
        AuthUserEntity authUser = null;
        try {
            authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
            Preconditions.checkNotNull(authUser.getId(), "userId不能为空");
        } catch (Exception e) {
            log.error("AuthUserController.delete.dto:{}", JSON.toJSONString(authUserDTO), e);
        }
        if (authUserService.removeById(authUser)) {
            return Result.success(true);
        } else {
            return Result.fail("删除失败");
        }
    }

    /**
     * 批量删除用户信息
     * @param authUserDTOList 用户列表
     * @return 删除结果
     */
    @OperationLog(value = "批量删除用户", module = "用户管理")
    @SaCheckPermission("system:user:delete")
    @PostMapping("/deleteBatch")
    public Result<Boolean> deleteBatch(@RequestBody List<AuthUserDTO> authUserDTOList) {
        List<AuthUserEntity> authUserList;
        try {
            authUserList = AuthUserDtoToEntityConverter.INSTANCE.dtoListToEntityList(authUserDTOList);
            authUserList = authUserList.stream().filter(authUser -> authUser.getId() != null).toList();
            if (authUserList.isEmpty()) {
                return Result.fail("请传入要删除的用户信息或者传入的列表中userId都为空");
            }
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
        if (authUserService.removeBatch(authUserList)) {
            return Result.success(true);
        } else {
            return Result.fail("删除失败");
        }
    }

    /**
     * 根据实体查询用户
     * @param authUserDTO 用户实体条件
     * @return 用户信息
     */
    @OperationLog(value = "查询用户信息", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @PostMapping("/getUserInfoByEntity")
    public Result<AuthUserDTO> getUserInfoByEntity(@RequestBody AuthUserDTO authUserDTO) {
        AuthUserEntity authUser = null;
        try {
            Preconditions.checkNotNull(authUserDTO.getId(), "userId不能为空");
            authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
        } catch (Exception e) {
            log.error("AuthUserController.getUserInfo.dto:{}", JSON.toJSONString(authUserDTO), e);
        }
        var userEntity = authUserService.findByAuthUserEntity(authUser);
        return Result.success(AuthUserDtoToEntityConverter.INSTANCE.entityToDto(userEntity));
    }

    /**
     * 根据用户id查询用户
     * @param id 用户ID
     * @return 用户信息
     */
    @OperationLog(value = "根据ID查询用户", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @GetMapping("/getUserInfoById")
    public Result<AuthUserDTO> getUserInfoById(@Param("id") String id) {
        try {
            Preconditions.checkNotNull(id, "id不能为空");
        } catch (Exception e) {
            log.error("AuthUserController.getUserInfo.id:{}", id, e);
            return Result.fail(e.getMessage());
        }
        var userEntity = authUserService.getById(id);
        return Result.success(AuthUserDtoToEntityConverter.INSTANCE.entityToDto(userEntity));
    }

    /**
     * 分页查询用户列表
     */
    @OperationLog(value = "分页查询用户列表", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @GetMapping("/page")
    public Result<com.mybatisflex.core.paginate.Page<AuthUserEntity>> page(
            @RequestParam(defaultValue = "1") Integer pageNumber,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        try {
            com.mybatisflex.core.query.QueryWrapper wrapper = com.mybatisflex.core.query.QueryWrapper.create()
                    .from(AuthUserEntity.class)
                    .where("deleted = 0");
            if (username != null && !username.isEmpty()) {
                wrapper.and("username LIKE ?", "%" + username + "%");
            }
            if (status != null) {
                wrapper.and("status = ?", status);
            }
            wrapper.orderBy("create_time", false);
            com.mybatisflex.core.paginate.Page<AuthUserEntity> page =
                    authUserService.page(new com.mybatisflex.core.paginate.Page<>(pageNumber, pageSize), wrapper);
            return Result.success(page);
        } catch (Exception e) {
            log.error("分页查询用户失败", e);
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 根据实体类条件查询用户
     * @param authUserDTO 查询条件
     * @return 用户列表
     */
    @OperationLog(value = "条件查询用户列表", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @PostMapping("/getUserInfoByCondition")
    public Result<List<AuthUserDTO>> getUserInfoByCondition(@RequestBody AuthUserDTO authUserDTO) {
        List<AuthUserEntity> authUserList = null;
        try {
            AuthUserEntity authUser = AuthUserDtoToEntityConverter.INSTANCE.dtoToEntity(authUserDTO);
            authUserList = authUserService.selectListByCondition(authUser);
        } catch (Exception e) {
            log.error("AuthUserController.getUserInfo.dto:{}", JSON.toJSONString(authUserDTO), e);
            return Result.fail(e.getMessage());
        }
        return Result.success(AuthUserDtoToEntityConverter.INSTANCE.entityListToDtoList(authUserList));
    }

    @OperationLog(value = "查询用户角色", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @GetMapping("/{userId}/roles")
    public Result<Map<String, Object>> getUserRoles(@PathVariable Long userId) {
        try {
            Preconditions.checkNotNull(userId, "userId不能为空");
            List<Long> roleIds = authUserRoleService.getRoleIdsByUserId(userId);
            List<AuthRoleEntity> roles = authRoleService.getRolesByUserId(userId);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("roleIds", roleIds);
            result.put("roles", roles);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询用户角色失败: userId={}", userId, e);
            return Result.fail("查询用户角色失败: " + e.getMessage());
        }
    }

    @OperationLog(value = "更新用户角色", module = "用户管理")
    @SaCheckPermission("system:user:edit")
    @PutMapping("/{userId}/roles")
    public Result<Boolean> updateUserRoles(@PathVariable Long userId, @RequestBody List<Long> roleIds) {
        try {
            Preconditions.checkNotNull(userId, "userId不能为空");
            AuthUserEntity user = authUserService.getById(userId);
            Preconditions.checkNotNull(user, "用户不存在");

            authUserRoleService.deleteByUserId(userId);
            if (roleIds != null && !roleIds.isEmpty()) {
                boolean success = authUserRoleService.assignRoles(userId, roleIds);
                return success ? Result.success(true) : Result.fail("更新用户角色失败");
            }
            return Result.success(true);
        } catch (Exception e) {
            log.error("更新用户角色失败: userId={}, roleIds={}", userId, roleIds, e);
            return Result.fail("更新用户角色失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户的角色和权限信息
     * <p>该接口对外提供，用于其他服务获取当前用户的权限和角色信息。</p>
     * <h3>使用场景：</h3>
     * <ul>
     *   <li>前端获取当前用户权限进行菜单/按钮权限控制</li>
     *   <li>其他微服务通过Feign调用获取用户权限信息</li>
     *   <li>网关层进行权限校验</li>
     * </ul>
     * @return 用户角色权限信息
     * @see UserRolePermissionVO
     */
    @OperationLog(value = "导出用户列表", module = "用户管理")
    @SaCheckPermission("system:user:view")
    @GetMapping("/export")
    public void exportUsers(@RequestParam(required = false) String username,
                            @RequestParam(required = false) Integer status,
                            HttpServletResponse response) throws IOException {
        QueryWrapper wrapper = QueryWrapper.create()
                .from(AuthUserEntity.class)
                .where("deleted = 0");
        if (username != null && !username.isBlank()) {
            wrapper.and("username LIKE ?", "%" + username.trim() + "%");
        }
        if (status != null) {
            wrapper.and("status = ?", status);
        }
        wrapper.orderBy("create_time", false);

        List<AuthUserEntity> userList = authUserService.list(wrapper);
        String fileName = URLEncoder.encode(
                "users-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".csv",
                StandardCharsets.UTF_8
        );

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);

        PrintWriter writer = response.getWriter();
        writer.write('\ufeff');
        writer.println("username,nickname,realName,email,phone,status,userType,remark,createTime");

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (AuthUserEntity user : userList) {
            writer.println(String.join(",",
                    escapeCsv(user.getUsername()),
                    escapeCsv(user.getNickname()),
                    escapeCsv(user.getRealName()),
                    escapeCsv(user.getEmail()),
                    escapeCsv(user.getPhone()),
                    escapeCsv(user.getStatus() == null ? "1" : String.valueOf(user.getStatus())),
                    escapeCsv(user.getUserType()),
                    escapeCsv(user.getRemark()),
                    escapeCsv(user.getCreateTime() == null ? "" : dateFormat.format(user.getCreateTime()))
            ));
        }
        writer.flush();
    }

    @OperationLog(value = "导入用户", module = "用户管理", saveParams = false)
    @SaCheckPermission("system:user:edit")
    @PostMapping("/import")
    public Result<Map<String, Object>> importUsers(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.fail("请上传 CSV 文件");
        }

        int imported = 0;
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return Result.fail("导入文件内容为空");
            }

            Map<Integer, String> headerMapping = resolveHeaderMapping(parseCsvLine(stripBom(headerLine)));
            if (!headerMapping.containsValue("username")) {
                return Result.fail("CSV 缺少“用户名”列");
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }

                try {
                    Map<String, String> rowData = mapRowData(headerMapping, parseCsvLine(line));
                    String username = safeTrim(rowData.get("username"));
                    if (username.isEmpty()) {
                        skipped++;
                        errors.add("第 " + lineNumber + " 行缺少用户名");
                        continue;
                    }

                    String password = safeTrim(rowData.get("password"));
                    String nickname = safeTrim(rowData.get("nickname"));
                    String realName = safeTrim(rowData.get("realName"));
                    String email = safeTrim(rowData.get("email"));
                    String phone = safeTrim(rowData.get("phone"));
                    String userType = safeTrim(rowData.get("userType"));
                    String remark = safeTrim(rowData.get("remark"));
                    Integer rowStatus = parseStatus(rowData.get("status"));

                    AuthUserEntity existingUser = authUserService.getOne(QueryWrapper.create()
                            .from(AuthUserEntity.class)
                            .where("username = ?", username)
                            .and("deleted = 0"));

                    if (existingUser == null) {
                        AuthUserEntity entity = new AuthUserEntity();
                        entity.setUsername(username);
                        entity.setPassword(password.isEmpty() ? "123456" : password);
                        entity.setNickname(nickname.isEmpty() ? username : nickname);
                        entity.setRealName(realName.isEmpty() ? null : realName);
                        entity.setEmail(email.isEmpty() ? null : email);
                        entity.setPhone(phone.isEmpty() ? null : phone);
                        entity.setStatus(rowStatus);
                        entity.setUserType(userType.isEmpty() ? null : userType);
                        entity.setRemark(remark.isEmpty() ? null : remark);
                        entity.setRegisterSource("import");
                        authUserService.register(entity);
                        imported++;
                    } else {
                        AuthUserEntity updateEntity = new AuthUserEntity();
                        updateEntity.setId(existingUser.getId());
                        updateEntity.setNickname(nickname.isEmpty() ? existingUser.getNickname() : nickname);
                        updateEntity.setRealName(realName.isEmpty() ? existingUser.getRealName() : realName);
                        updateEntity.setEmail(email.isEmpty() ? existingUser.getEmail() : email);
                        updateEntity.setPhone(phone.isEmpty() ? existingUser.getPhone() : phone);
                        updateEntity.setStatus(rowStatus == null ? existingUser.getStatus() : rowStatus);
                        updateEntity.setUserType(userType.isEmpty() ? existingUser.getUserType() : userType);
                        updateEntity.setRemark(remark.isEmpty() ? existingUser.getRemark() : remark);
                        if (!password.isEmpty()) {
                            updateEntity.setPassword(BCrypt.hashpw(password));
                        }
                        authUserService.updateById(updateEntity);
                        updated++;
                    }
                } catch (Exception rowException) {
                    skipped++;
                    errors.add("第 " + lineNumber + " 行处理失败: " + rowException.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("导入用户失败", e);
            return Result.fail("导入失败: " + e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("imported", imported);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("errors", errors);
        return Result.success("导入完成", result);
    }

    @OperationLog(value = "获取当前用户角色权限", module = "用户管理")
    @SaCheckLogin
    @GetMapping("/getCurrentUserRolePermission")
    public Result<UserRolePermissionVO> getCurrentUserRolePermission() {
        try {
            Long userId = StpUtil.getLoginIdAsLong();
            AuthUserEntity userEntity = authUserService.getById(userId);
            if (userEntity == null) {
                return Result.fail("用户不存在");
            }
            List<String> roles = authRoleService.getRoleCodesByUserId(userId);
            List<String> permissions = authPermissionService.getPermissionCodesByUserId(userId);
            UserRolePermissionVO vo = new UserRolePermissionVO();
            vo.setUserId(userId);
            vo.setUsername(userEntity.getUsername());
            vo.setNickname(userEntity.getNickname());
            vo.setRealName(userEntity.getRealName());
            vo.setEmail(userEntity.getEmail());
            vo.setPhone(userEntity.getPhone());
            vo.setAvatar(userEntity.getAvatar());
            vo.setGender(userEntity.getGender());
            vo.setBirthday(userEntity.getBirthday());
            vo.setRemark(userEntity.getRemark());
            vo.setRoles(roles);
            vo.setPermissions(permissions);
            return Result.success(vo);
        } catch (Exception e) {
            log.error("获取当前用户角色权限信息失败", e);
            return Result.fail("获取用户角色权限信息失败: " + e.getMessage());
        }
    }
    private String stripBom(String value) {
        if (value != null && !value.isEmpty() && value.charAt(0) == '\ufeff') {
            return value.substring(1);
        }
        return value;
    }

    private Map<Integer, String> resolveHeaderMapping(List<String> headers) {
        Map<Integer, String> mapping = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String normalized = normalizeHeader(headers.get(i));
            if (!normalized.isEmpty()) {
                mapping.put(i, normalized);
            }
        }
        return mapping;
    }

    private String normalizeHeader(String header) {
        String value = safeTrim(header).toLowerCase(Locale.ROOT);
        return switch (value) {
            case "用户名", "username" -> "username";
            case "昵称", "nickname" -> "nickname";
            case "真实姓名", "realname", "real_name" -> "realName";
            case "邮箱", "email" -> "email";
            case "手机号", "phone", "mobile" -> "phone";
            case "状态", "status" -> "status";
            case "用户类型", "usertype", "user_type" -> "userType";
            case "备注", "remark" -> "remark";
            case "密码", "password" -> "password";
            default -> "";
        };
    }

    private Map<String, String> mapRowData(Map<Integer, String> headerMapping, List<String> row) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, String> entry : headerMapping.entrySet()) {
            int index = entry.getKey();
            result.put(entry.getValue(), index < row.size() ? row.get(index) : "");
        }
        return result;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        if (line == null) {
            return values;
        }

        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        values.add(current.toString());
        return values.stream().map(this::stripBom).collect(Collectors.toList());
    }

    private Integer parseStatus(String statusValue) {
        String value = safeTrim(statusValue);
        if (value.isEmpty()) {
            return 1;
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        if (Arrays.asList("1", "正常", "启用", "enabled", "active").contains(normalized)) {
            return 1;
        }
        if (Arrays.asList("0", "禁用", "停用", "disabled", "inactive").contains(normalized)) {
            return 0;
        }
        return 1;
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
