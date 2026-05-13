package com.botter.auth.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户问卷答案实体
 */
@Data
@Table("questionnaire_answer")
public class QuestionnaireAnswerEntity {
    
    @Id(keyType = KeyType.Auto)
    private Long id;
    
    private Long userId;
    
    private Long questionnaireId;
    
    private Long questionId;
    
    private String answerValue;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
