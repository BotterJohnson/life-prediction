package com.botter.data.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 个人健康数据实体类
 *
 * @author Botter
 */
@Data
@Table("personal_health_data")
public class PersonalHealthDataEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** 用户ID */
    @Column("user_id")
    private Long userId;

    /** 记录日期 */
    @Column("record_date")
    private Date recordDate;

    // ========== 基础信息 ==========
    /** 身高(cm) */
    @Column("height")
    private BigDecimal height;

    /** 体重(kg) */
    @Column("weight")
    private BigDecimal weight;

    /** BMI指数 */
    @Column("bmi")
    private BigDecimal bmi;

    /** 腰围(cm) */
    @Column("waist_circumference")
    private BigDecimal waistCircumference;

    /** 臀围(cm) */
    @Column("hip_circumference")
    private BigDecimal hipCircumference;

    // ========== 血压血糖 ==========
    /** 收缩压(mmHg) */
    @Column("systolic_pressure")
    private Integer systolicPressure;

    /** 舒张压(mmHg) */
    @Column("diastolic_pressure")
    private Integer diastolicPressure;

    /** 心率(次/分) */
    @Column("heart_rate")
    private Integer heartRate;

    /** 血糖(mmol/L) */
    @Column("blood_sugar")
    private BigDecimal bloodSugar;

    /** 血糖类型 */
    @Column("blood_sugar_type")
    private String bloodSugarType;

    // ========== 生活习惯 ==========
    /** 是否吸烟 */
    @Column("smoking")
    private Integer smoking;

    /** 吸烟年数 */
    @Column("smoking_years")
    private Integer smokingYears;

    /** 每日吸烟量 */
    @Column("daily_cigarettes")
    private Integer dailyCigarettes;

    /** 是否饮酒 */
    @Column("drinking")
    private Integer drinking;

    /** 饮酒频率 */
    @Column("drinking_frequency")
    private String drinkingFrequency;

    /** 运动频率 */
    @Column("exercise_frequency")
    private String exerciseFrequency;

    /** 每次运动时长(分钟) */
    @Column("exercise_duration")
    private Integer exerciseDuration;

    /** 每日睡眠时长(小时) */
    @Column("sleep_hours")
    private BigDecimal sleepHours;

    /** 睡眠质量 */
    @Column("sleep_quality")
    private String sleepQuality;

    // ========== 饮食习惯 ==========
    /** 饮食偏好 */
    @Column("diet_preference")
    private String dietPreference;

    /** 盐摄入 */
    @Column("salt_intake")
    private String saltIntake;

    /** 糖摄入 */
    @Column("sugar_intake")
    private String sugarIntake;

    // ========== 心理健康 ==========
    /** 压力水平(0-100) */
    @Column("stress_level")
    private Integer stressLevel;

    /** 心理状态 */
    @Column("mental_state")
    private String mentalState;

    // ========== 疾病史 ==========
    /** 慢性病(JSON数组) */
    @Column("chronic_diseases")
    private String chronicDiseases;

    /** 家族病史(JSON数组) */
    @Column("family_history")
    private String familyHistory;

    /** 备注 */
    @Column("remark")
    private String remark;

    /** 数据来源 */
    @Column("data_source")
    private String dataSource;

    @Column("create_time")
    private Date createTime;

    @Column("update_time")
    private Date updateTime;

    @Column("deleted")
    private Integer deleted;
}
