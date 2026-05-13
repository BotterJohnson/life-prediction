package com.botter.auth.enums;

import lombok.Getter;

/**
 * 权限资源枚举
 * 格式: 模块:操作:资源
 */

@Getter
public enum PermissionEnum {
    
    // ========== 系统管理权限 ==========
    SYSTEM_USER_VIEW("system:user:view", "查看用户列表"),
    SYSTEM_USER_CREATE("system:user:create", "创建用户"),
    SYSTEM_USER_EDIT("system:user:edit", "编辑用户"),
    SYSTEM_USER_DELETE("system:user:delete", "删除用户"),
    SYSTEM_USER_RESET_PWD("system:user:reset-pwd", "重置密码"),
    
    SYSTEM_ROLE_VIEW("system:role:view", "查看角色"),
    SYSTEM_ROLE_CREATE("system:role:create", "创建角色"),
    SYSTEM_ROLE_EDIT("system:role:edit", "编辑角色"),
    SYSTEM_ROLE_DELETE("system:role:delete", "删除角色"),
    SYSTEM_ROLE_ASSIGN("system:role:assign", "分配权限"),
    
    SYSTEM_MENU_VIEW("system:menu:view", "查看菜单"),
    SYSTEM_MENU_EDIT("system:menu:edit", "编辑菜单"),

    SYSTEM_LOG_VIEW("system:log:view", "查看日志"),
    SYSTEM_LOG_EXPORT("system:log:export", "导出日志"),
    SYSTEM_CONFIG_VIEW("system:config:view", "查看配置"),
    SYSTEM_CONFIG_EDIT("system:config:edit", "修改配置"),
    
    // ========== 健康数据权限 ==========
    HEALTH_DATA_VIEW_SELF("health:data:view:self", "查看本人数据"),
    HEALTH_DATA_VIEW_ALL("health:data:view:all", "查看所有数据"),
    HEALTH_DATA_EDIT_SELF("health:data:edit:self", "编辑本人数据"),
    HEALTH_DATA_EDIT_ALL("health:data:edit:all", "编辑所有数据"),
    HEALTH_DATA_DELETE("health:data:delete", "删除健康数据"),
    HEALTH_DATA_EXPORT("health:data:export", "导出健康数据"),
    HEALTH_DATA_SENSITIVE_VIEW("health:data:sensitive:view", "查看敏感数据(基因等)"),
    
    // ========== 预测功能权限 ==========
    PREDICT_SUBMIT("predict:submit", "提交预测请求"),
    PREDICT_VIEW_RESULT("predict:result:view", "查看预测结果"),
    PREDICT_BATCH("predict:batch", "批量预测"),
    PREDICT_ADVANCED("predict:advanced", "高级预测功能"),
    
    // ========== 报告权限 ==========
    REPORT_GENERATE("report:generate", "生成报告"),
    REPORT_VIEW_SELF("report:view:self", "查看本人报告"),
    REPORT_VIEW_ALL("report:view:all", "查看所有报告"),
    REPORT_DOWNLOAD("report:download", "下载报告"),
    REPORT_SHARE("report:share", "分享报告"),
    
    // ========== 医院管理权限 ==========
    HOSPITAL_PATIENT_VIEW("hospital:patient:view", "查看患者列表"),
    HOSPITAL_PATIENT_DETAIL("hospital:patient:detail", "查看患者详情"),
    HOSPITAL_PATIENT_ASSIGN("hospital:patient:assign", "分配患者"),
    HOSPITAL_DIAGNOSIS_ADD("hospital:diagnosis:add", "添加诊断"),
    HOSPITAL_PRESCRIPTION_ADD("hospital:prescription:add", "开具处方"),
    HOSPITAL_DATA_UPLOAD("hospital:data:upload", "上传检查数据"),
    
    // ========== 数据分析权限 ==========
    ANALYSIS_DASHBOARD_VIEW("analysis:dashboard:view", "查看数据看板"),
    ANALYSIS_REPORT_CREATE("analysis:report:create", "创建分析报告"),
    ANALYSIS_DATA_EXPORT("analysis:data:export", "导出分析数据"),
    ANALYSIS_ANONYMIZED_DATA("analysis:anonymized:access", "访问匿名化数据"),
    
    // ========== API权限 ==========
    API_CALL("api:call", "调用API接口"),
    API_UPLOAD_DEVICE_DATA("api:device:upload", "上传设备数据");

    //待扩展，佩戴带设备权限
    
    private final String code;
    private final String description;
    PermissionEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }
    public static PermissionEnum getByCode(String code) {
        for (PermissionEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}