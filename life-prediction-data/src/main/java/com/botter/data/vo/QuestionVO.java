package com.botter.data.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

/**
 * 题目VO
 */
@Data
public class QuestionVO {
    private Long id;
    private Long questionnaireId;
    private String questionKey;
    private String questionType;
    private String titleZh;
    private String titleEn;
    private String descriptionZh;
    private String descriptionEn;
    private String icon;
    private String iconColor;
    private Integer required;
    private Integer sortOrder;
    private Integer stepNumber;
    private JsonNode config;  // JSON对象
    private String defaultValue;
    private String validationRule;
    private Integer status;
}
