package com.botter.data.mapper;

import com.botter.data.entity.QuestionnaireQuestionEntity;
import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 问卷题目Mapper
 */
@Mapper
public interface QuestionnaireQuestionMapper extends BaseMapper<QuestionnaireQuestionEntity> {
}
