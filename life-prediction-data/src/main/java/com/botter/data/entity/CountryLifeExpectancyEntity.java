package com.botter.data.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 国家寿命数据实体类
 *
 * @author Botter
 */
@Data
@Table("country_life_expectancy")
public class CountryLifeExpectancyEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** 国家/地区代码(ISO 3166-1) */
    @Column("country_code")
    private String countryCode;

    /** 国家/地区名称 */
    @Column("country_name")
    private String countryName;

    /** 国家/地区中文名称 */
    @Column("country_name_cn")
    private String countryNameCn;

    /** 所属区域 */
    @Column("region")
    private String region;

    /** 统计年份 */
    @Column("year")
    private Integer year;

    /** 总体预期寿命 */
    @Column("life_expectancy_total")
    private BigDecimal lifeExpectancyTotal;

    /** 男性预期寿命 */
    @Column("life_expectancy_male")
    private BigDecimal lifeExpectancyMale;

    /** 女性预期寿命 */
    @Column("life_expectancy_female")
    private BigDecimal lifeExpectancyFemale;

    /** 健康预期寿命 */
    @Column("healthy_life_expectancy")
    private BigDecimal healthyLifeExpectancy;

    /** 人口数量 */
    @Column("population")
    private Long population;

    /** 人均GDP(美元) */
    @Column("gdp_per_capita")
    private BigDecimal gdpPerCapita;

    /** 医疗支出占GDP比例(%) */
    @Column("healthcare_expenditure")
    private BigDecimal healthcareExpenditure;

    /** 数据来源 */
    @Column("data_source")
    private String dataSource;

    /** 备注 */
    @Column("remark")
    private String remark;

    @Column("create_time")
    private Date createTime;

    @Column("update_time")
    private Date updateTime;

    @Column("deleted")
    private Integer deleted;
}
