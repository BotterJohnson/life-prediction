package com.botter.auth.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson2.JSON;
import com.botter.auth.annotation.OperationLog;
import com.botter.auth.entity.AuthUserEntity;
import com.botter.auth.entity.SysOperationLogEntity;
import com.botter.auth.service.IAuthUserService;
import com.botter.auth.service.ISysOperationLogService;
import com.botter.common.utils.RequestUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Date;
import java.util.UUID;

/**
 * 操作日志切面
 */
@Slf4j
@Aspect
@Component
public class OperationLogAspect {

    @Resource
    private ISysOperationLogService operationLogService;

    @Resource
    private IAuthUserService authUserService;

    /**
     * 切点：所有标注了@OperationLog注解的方法
     */
    @Pointcut("@annotation(com.botter.auth.annotation.OperationLog)")
    public void operationLogPointcut() {}

    /**
     * 环绕通知
     */
    @Around("operationLogPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        SysOperationLogEntity logEntity = new SysOperationLogEntity();
        logEntity.setTraceId(UUID.randomUUID().toString().replace("-", ""));
        logEntity.setCreateTime(new Date());

        // 获取方法信息
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        OperationLog operationLog = method.getAnnotation(OperationLog.class);

        // 设置模块和操作描述
        if (!operationLog.module().isEmpty()) {
            logEntity.setModule(operationLog.module());
        }
        logEntity.setOperation(operationLog.value());
        logEntity.setMethod(signature.getDeclaringTypeName() + "." + method.getName());

        // 获取当前用户信息
        try {
            if (StpUtil.isLogin()) {
                Long userId = StpUtil.getLoginIdAsLong();
                logEntity.setUserId(userId);
                AuthUserEntity user = authUserService.getById(userId);
                if (user != null) {
                    logEntity.setUsername(user.getUsername());
                }
            }
        } catch (Exception e) {
            log.debug("获取当前用户信息失败: {}", e.getMessage());
        }

        // 记录请求参数
        if (operationLog.saveParams()) {
            try {
                Object[] args = joinPoint.getArgs();
                String params = JSON.toJSONString(args);
                // 限制参数长度，避免过长
                if (params.length() > 2000) {
                    params = params.substring(0, 2000) + "...";
                }
                logEntity.setParams(params);
            } catch (Exception e) {
                log.debug("序列化请求参数失败: {}", e.getMessage());
            }
        }

        // 设置IP和UserAgent
        logEntity.setIp(RequestUtils.getClientIp());
        logEntity.setUserAgent(RequestUtils.getUserAgent());

        Object result = null;
        try {
            // 执行目标方法
            result = joinPoint.proceed();
            logEntity.setStatus(1); // 成功

            // 记录返回结果
            if (operationLog.saveResult() && result != null) {
                try {
                    String resultStr = JSON.toJSONString(result);
                    if (resultStr.length() > 2000) {
                        resultStr = resultStr.substring(0, 2000) + "...";
                    }
                    logEntity.setResult(resultStr);
                } catch (Exception e) {
                    log.debug("序列化返回结果失败: {}", e.getMessage());
                }
            }
        } catch (Throwable e) {
            logEntity.setStatus(0); // 失败
            logEntity.setErrorMsg(e.getMessage());
            throw e;
        } finally {
            // 计算耗时
            long costTime = System.currentTimeMillis() - startTime;
            logEntity.setCostTime((int) costTime);
            // 异步保存日志
            operationLogService.saveLogAsync(logEntity);
        }

        return result;
    }
}
