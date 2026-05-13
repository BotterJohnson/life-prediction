package com.botter.auth.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.botter.auth.entity.AuthRoleEntity;
import com.botter.auth.entity.AuthUserEntity;
import com.botter.auth.entity.AuthUserRoleEntity;
import com.botter.auth.enums.RoleEnum;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.service.IAuthUserRoleService;
import com.botter.auth.service.IAuthUserService;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.query.QueryWrapper;
import com.xkcoding.justauth.AuthRequestFactory;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthResponse;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.request.AuthRequest;
import me.zhyd.oauth.utils.AuthStateUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URLEncoder;
import java.net.http.HttpConnectTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Slf4j
@RestController
@RequestMapping("/social")
public class SocialAuthController {

    @Resource
    private AuthRequestFactory factory;

    @Resource
    private IAuthUserService authUserService;

    @Resource
    private IAuthUserRoleService authUserRoleService;

    @Resource
    private IAuthRoleService authRoleService;

    @GetMapping("/render/{source}")
    public void renderAuth(@PathVariable String source, HttpServletResponse response) throws IOException {
        AuthRequest authRequest = factory.get(source);
        String authorizeUrl = authRequest.authorize(AuthStateUtils.createState());
        response.sendRedirect(authorizeUrl);
    }

    @RequestMapping("/callback/{source}")
    public void login(@PathVariable String source, AuthCallback callback, HttpServletResponse httpResponse) throws IOException {
        String frontendUrl = "http://localhost:3000/login";
        try {
            AuthRequest authRequest = factory.get(source);
            AuthResponse<AuthUser> response = authRequest.login(callback);

            if (response.ok()) {
                AuthUser socialUser = response.getData();
                log.info("社交登录成功: platform={}, uuid={}", source, socialUser.getUuid());

                AuthUserEntity user = findOrCreateUser(source, socialUser);

                StpUtil.login(user.getId());
                String token = StpUtil.getTokenValue();
                httpResponse.sendRedirect(frontendUrl + "?token=" + token + "&msg=social_success");
                return;
            }

            String friendlyMessage = buildFriendlyErrorMessage(source, response.getMsg(), null);
            log.error("社交登录失败: platform={}, rawMsg={}, friendlyMsg={}", source, response.getMsg(), friendlyMessage);
            httpResponse.sendRedirect(buildErrorRedirectUrl(frontendUrl, source, friendlyMessage));
        } catch (Exception ex) {
            String friendlyMessage = buildFriendlyErrorMessage(source, ex.getMessage(), ex);
            log.error("社交登录失败: platform={}, msg={}", source, friendlyMessage, ex);
            httpResponse.sendRedirect(buildErrorRedirectUrl(frontendUrl, source, friendlyMessage));
        }
    }

    private String buildErrorRedirectUrl(String frontendUrl, String source, String message) {
        String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8);
        String encodedSource = URLEncoder.encode(source, StandardCharsets.UTF_8);
        return frontendUrl + "?source=" + encodedSource + "&error=" + encodedMessage;
    }

    private String buildFriendlyErrorMessage(String source, String rawMessage, Throwable throwable) {
        String sourceName = resolveSourceName(source);
        Throwable rootCause = resolveRootCause(throwable);
        String normalizedMessage = rawMessage == null ? "" : rawMessage.toLowerCase(Locale.ROOT);

        if (rootCause instanceof HttpConnectTimeoutException
                || rootCause instanceof ConnectException
                || normalizedMessage.contains("connect timed out")
                || normalizedMessage.contains("http connect timed out")
                || normalizedMessage.contains("timed out")) {
            return sourceName + " 登录失败：认证服务连接超时。请检查服务端网络是否可以访问外网；如果当前环境无法直连 Google，请为 JustAuth 服务配置 HTTP 代理后重试。";
        }

        if (normalizedMessage.contains("state")) {
            return sourceName + " 登录失败：授权状态已失效，请从登录页重新发起授权。";
        }

        if (normalizedMessage.contains("redirect")) {
            return sourceName + " 登录失败：回调地址配置不一致，请检查 OAuth 平台中的回调地址设置。";
        }

        if (normalizedMessage.contains("client") || normalizedMessage.contains("secret")) {
            return sourceName + " 登录失败：客户端配置无效，请检查 client-id 和 client-secret。";
        }

        return sourceName + " 登录失败，请稍后重试。";
    }

    private Throwable resolveRootCause(Throwable throwable) {
        if (throwable == null) {
            return null;
        }

        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }

    private String resolveSourceName(String source) {
        if (source == null || source.isBlank()) {
            return "社交平台";
        }

        return switch (source.toLowerCase(Locale.ROOT)) {
            case "google" -> "Google";
            case "github" -> "GitHub";
            default -> source;
        };
    }

    private AuthUserEntity findOrCreateUser(String source, AuthUser socialUser) {
        String socialUsername = source + "_" + socialUser.getUuid().substring(0, 8);

        // 社交登录只允许绑定到系统创建的专属社交账号，禁止按邮箱兜底关联已有本地账号。
        // 否则一旦第三方邮箱与管理员邮箱重复，就可能直接登录到 root/botter 等高权限账号。
        AuthUserEntity user = authUserService.getOne(new QueryWrapper()
                .from(AuthUserEntity.class)
                .where("username = ?", socialUsername)
                .and("deleted = 0")
                .limit(1));

        if (user == null) {
            user = new AuthUserEntity();
            user.setId(DButils.nextId());
            user.setUsername(socialUsername);
            user.setNickname(socialUser.getNickname());
            user.setAvatar(socialUser.getAvatar());
            user.setEmail(socialUser.getEmail());
            user.setRegisterSource(source);
            user.setUserType(RoleEnum.NORMAL_USER.getCode());
            user.setStatus(1);
            user.setDeleted(0);
            user.setPassword("SOCIAL_LOGIN_USER");
            authUserService.save(user);
        }

        long roleCount = authUserRoleService.count(new QueryWrapper()
                .from(AuthUserRoleEntity.class)
                .where("user_id = ?", user.getId()));
        if (roleCount == 0) {
            AuthRoleEntity normalRole = authRoleService.getByRoleCode(RoleEnum.NORMAL_USER.getCode());
            if (normalRole != null) {
                AuthUserRoleEntity roleRel = new AuthUserRoleEntity();
                roleRel.setId(DButils.nextId());
                roleRel.setUserId(user.getId());
                roleRel.setRoleId(normalRole.getId());
                roleRel.setCreateTime(new java.util.Date());
                authUserRoleService.save(roleRel);
            } else {
                log.error("未找到普通用户角色[{}], 角色分配失败", RoleEnum.NORMAL_USER.getCode());
            }
        }

        return user;
    }
}
