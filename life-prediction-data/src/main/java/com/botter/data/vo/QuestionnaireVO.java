package com.botter.data.vo;

import lombok.Data;
import java.util.List;

/**
 * 问卷VO（包含题目列表）
 */
@Data
public class QuestionnaireVO {
    private Long id;
    private String title;
    private String description;
    private String ageGroup;
    private Integer status;
    private Integer version;
    private List<QuestionVO> questions;
}
