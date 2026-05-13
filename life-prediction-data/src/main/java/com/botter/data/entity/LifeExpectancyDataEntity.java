package com.botter.data.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.math.BigDecimal;

/**
 * WHO生命预期数据实体类
 * 对应表 life_expectancy_data
 *
 * @author Botter
 */
@Data
@Table("life_expectancy_data")
public class LifeExpectancyDataEntity {

    @Id(keyType = KeyType.Auto)
    private Integer id;

    /** 国家名称（原始数据） */
    @Column("Country")
    private String country;

    /** 地区名称（原始数据） */
    @Column("Region")
    private String region;

    /** 数据年份 */
    @Column("Year")
    private Integer year;

    /** 婴儿死亡率（每千例活产） */
    @Column("Infant_deaths")
    private BigDecimal infantDeaths;

    /** 五岁以下儿童死亡率（每千例活产） */
    @Column("Under_five_deaths")
    private BigDecimal underFiveDeaths;

    /** 成人死亡率（15-60岁死亡概率） */
    @Column("Adult_mortality")
    private BigDecimal adultMortality;

    /** 酒精消费量（升/人均） */
    @Column("Alcohol_consumption")
    private BigDecimal alcoholConsumption;

    /** 乙肝免疫覆盖率（%） */
    @Column("Hepatitis_B")
    private Integer hepatitisB;

    /** 麻疹病例数（每千人口） */
    @Column("Measles")
    private Integer measles;

    /** 平均身体质量指数 */
    @Column("BMI")
    private BigDecimal bmi;

    /** 脊髓灰质炎免疫覆盖率（%） */
    @Column("Polio")
    private Integer polio;

    /** 白喉免疫覆盖率（%） */
    @Column("Diphtheria")
    private Integer diphtheria;

    /** HIV发病率（%） */
    @Column("Incidents_HIV")
    private BigDecimal incidentsHiv;

    /** 人均GDP（美元） */
    @Column("GDP_per_capita")
    private Integer gdpPerCapita;

    /** 人口数量（百万） */
    @Column("Population_mln")
    private BigDecimal populationMln;

    /** 10-19岁消瘦率（%） */
    @Column("Thinness_ten_nineteen_years")
    private BigDecimal thinnessTenNineteenYears;

    /** 5-9岁消瘦率（%） */
    @Column("Thinness_five_nine_years")
    private BigDecimal thinnessFiveNineYears;

    /** 平均受教育年限 */
    @Column("Schooling")
    private BigDecimal schooling;

    /** 是否发达国家（1是/0否） */
    @Column("Economy_status_Developed")
    private Integer economyStatusDeveloped;

    /** 是否发展中国家（1是/0否） */
    @Column("Economy_status_Developing")
    private Integer economyStatusDeveloping;

    /** 预期寿命 */
    @Column("Life_expectancy")
    private BigDecimal lifeExpectancy;

    /** 标准化的国家名称 */
    @Column("country_req")
    private String countryReq;

    /** 标准化的地区名称 */
    @Column("region_req")
    private String regionReq;
}
