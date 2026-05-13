package com.botter.data.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问卷题目实体
 */
@Data
@Table("questionnaire_question")
public class QuestionnaireQuestionEntity {
    
    @Id(keyType = KeyType.Auto)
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
    
    private String config;  // JSON字符串
    
    private String defaultValue;
    
    private String validationRule;
    
    private Integer status;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
