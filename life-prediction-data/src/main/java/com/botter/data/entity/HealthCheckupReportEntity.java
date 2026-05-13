package com.botter.data.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 体检报告实体类
 *
 * @author Botter
 */
@Data
@Table("health_checkup_report")
public class HealthCheckupReportEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** 用户ID */
    @Column("user_id")
    private Long userId;

    /** 报告编号 */
    @Column("report_no")
    private String reportNo;

    /** 体检日期 */
    @Column("checkup_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private Date checkupDate;

    /** 体检机构 */
    @Column("checkup_institution")
    private String checkupInstitution;

    // ========== 常规检查 ==========
    @Column("height")
    private BigDecimal height;

    @Column("weight")
    private BigDecimal weight;

    @Column("bmi")
    private BigDecimal bmi;

    @Column("systolic_pressure")
    private Integer systolicPressure;

    @Column("diastolic_pressure")
    private Integer diastolicPressure;

    @Column("heart_rate")
    private Integer heartRate;

    // ========== 血常规 ==========
    /** 血红蛋白(g/L) */
    @Column("hemoglobin")
    private BigDecimal hemoglobin;

    /** 白细胞计数 */
    @Column("white_blood_cell")
    private BigDecimal whiteBloodCell;

    /** 血小板计数 */
    @Column("platelet")
    private BigDecimal platelet;

    // ========== 血脂 ==========
    /** 总胆固醇 */
    @Column("total_cholesterol")
    private BigDecimal totalCholesterol;

    /** 甘油三酯 */
    @Column("triglyceride")
    private BigDecimal triglyceride;

    /** 高密度脂蛋白 */
    @Column("hdl_cholesterol")
    private BigDecimal hdlCholesterol;

    /** 低密度脂蛋白 */
    @Column("ldl_cholesterol")
    private BigDecimal ldlCholesterol;

    // ========== 血糖 ==========
    /** 空腹血糖 */
    @Column("fasting_blood_sugar")
    private BigDecimal fastingBloodSugar;

    /** 糖化血红蛋白 */
    @Column("hba1c")
    private BigDecimal hba1c;

    // ========== 肝功能 ==========
    @Column("alt")
    private BigDecimal alt;

    @Column("ast")
    private BigDecimal ast;

    // ========== 肾功能 ==========
    @Column("creatinine")
    private BigDecimal creatinine;

    @Column("uric_acid")
    private BigDecimal uricAcid;

    // ========== 综合评估 ==========
    /** 健康评分 */
    @Column("health_score")
    private Integer healthScore;

    /** 风险等级 */
    @Column("risk_level")
    private String riskLevel;

    /** 异常项目(JSON) */
    @Column("abnormal_items")
    private String abnormalItems;

    /** 健康建议 */
    @Column("suggestions")
    private String suggestions;

    /** 报告文件URL */
    @Column("report_file_url")
    private String reportFileUrl;

    @Column("remark")
    private String remark;

    @Column("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date createTime;

    @Column("update_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date updateTime;

    @Column("deleted")
    private Integer deleted;
}
