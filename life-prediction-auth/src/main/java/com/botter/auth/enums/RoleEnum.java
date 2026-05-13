package com.botter.auth.enums;

import lombok.Data;
import lombok.Getter;

@Getter
public enum RoleEnum {
    
    // ========== 系统管理层 ==========
    ROOT("root", "超级管理员", 1, "系统最高权限,不可删除"),
    SYSTEM_ADMIN("system_admin", "系统管理员", 2, "平台运营管理"),
    SECURITY_ADMIN("security_admin", "安全管理员", 3, "数据安全、审计日志管理"),
    
    // ========== 医疗机构层 ==========
    HOSPITAL_ADMIN("hospital_admin", "医院管理员", 10, "医院账号管理、数据统计"),
    DOCTOR("doctor", "医生", 11, "查看患者数据、开具建议"),
    NURSE("nurse", "护士", 12, "录入健康数据、协助医生"),
    MEDICAL_TECHNICIAN("medical_tech", "医技人员", 13, "上传检验报告、影像数据"),
    
    // ========== 数据分析层 ==========
    DATA_ANALYST("data_analyst", "数据分析师", 20, "查看脱敏数据、生成报表"),
    RESEARCHER("researcher", "科研人员", 21, "访问匿名化数据集"),
    
    // ========== 业务运营层 ==========
    CUSTOMER_SERVICE("customer_service", "客服", 30, "处理用户咨询、问题工单"),
    CONTENT_OPERATOR("content_operator", "内容运营", 31, "健康知识编辑发布"),
    
    // ========== 普通用户层 ==========
    NORMAL_USER("normal_user", "普通用户", 100, "个人健康数据管理"),
    VIP_USER("vip_user", "VIP用户", 101, "高级功能、优先服务"),
    FAMILY_USER("family_user", "家庭用户", 102, "管理家庭成员健康档案"),
    
    // ========== 第三方集成 ==========
    WEARABLE_DEVICE("wearable_device", "可穿戴设备", 200, "上传设备数据"),
    THIRD_PARTY_APP("third_party_app", "第三方应用", 201, "API接口调用");

    private  String code;
    private  String name;
    private  Integer level; // 级别越小权限越高
    private  String description;

    RoleEnum(String role, String roleName, int code, String description) {
        this.code = role;
        this.name = roleName;
        this.level = code;
        this.description = description;
    }

    public static RoleEnum getByCode(String code) {
        for (RoleEnum role : RoleEnum.values()) {
            if (role.code.equals(code)) {
                return role;
            }
        }
        return null;
    }
}