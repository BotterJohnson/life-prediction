package com.botter.auth.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问卷实体
 */
@Data
@Table("questionnaire")
public class QuestionnaireEntity {
    
    @Id(keyType = KeyType.Auto)
    private Long id;
    
    private String title;
    
    private String description;
    
    private String ageGroup;
    
    private Integer status;
    
    private Integer version;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
    
    private Long createBy;
    
    private Long updateBy;
}
