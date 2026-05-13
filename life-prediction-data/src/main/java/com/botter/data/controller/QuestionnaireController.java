package com.botter.data.controller;

import com.botter.common.entity.Result;
import com.botter.data.entity.QuestionnaireEntity;
import com.botter.data.entity.QuestionnaireQuestionEntity;
import com.botter.data.mapper.QuestionnaireMapper;
import com.botter.data.mapper.QuestionnaireQuestionMapper;
import com.botter.data.vo.QuestionVO;
import com.botter.data.vo.QuestionnaireVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 问卷控制器（用户端）
 */
@RestController
@RequestMapping("/api/v1/questionnaire")
@RequiredArgsConstructor
public class QuestionnaireController {
    
    private final QuestionnaireMapper questionnaireMapper;
    private final QuestionnaireQuestionMapper questionMapper;
    private final ObjectMapper objectMapper;
    
    /**
     * 根据年龄段获取问卷
     */
    @GetMapping("/by-age-group/{ageGroup}")
    public Result<QuestionnaireVO> getByAgeGroup(@PathVariable String ageGroup) {
        try {
            // 查询问卷
            QueryWrapper wrapper = QueryWrapper.create()
                    .where("age_group = ? AND status = 1", ageGroup)
                    .orderBy("version DESC")
                    .limit(1);
            
            QuestionnaireEntity questionnaire = questionnaireMapper.selectOneByQuery(wrapper);
            if (questionnaire == null) {
                return Result.fail("未找到对应年龄段的问卷");
            }
            
            // 查询题目列表
            List<QuestionnaireQuestionEntity> questions = questionMapper.selectListByQuery(
                    QueryWrapper.create()
                            .where("questionnaire_id = ? AND status = 1", questionnaire.getId())
                            .orderBy("sort_order ASC")
            );
            
            // 组装VO
            QuestionnaireVO vo = new QuestionnaireVO();
            vo.setId(questionnaire.getId());
            vo.setTitle(questionnaire.getTitle());
            vo.setDescription(questionnaire.getDescription());
            vo.setAgeGroup(questionnaire.getAgeGroup());
            vo.setStatus(questionnaire.getStatus());
            vo.setVersion(questionnaire.getVersion());
            
            List<QuestionVO> questionVOs = questions.stream().map(q -> {
                QuestionVO qvo = new QuestionVO();
                qvo.setId(q.getId());
                qvo.setQuestionnaireId(q.getQuestionnaireId());
                qvo.setQuestionKey(q.getQuestionKey());
                qvo.setQuestionType(q.getQuestionType());
                qvo.setTitleZh(q.getTitleZh());
                qvo.setTitleEn(q.getTitleEn());
                qvo.setDescriptionZh(q.getDescriptionZh());
                qvo.setDescriptionEn(q.getDescriptionEn());
                qvo.setIcon(q.getIcon());
                qvo.setIconColor(q.getIconColor());
                qvo.setRequired(q.getRequired());
                qvo.setSortOrder(q.getSortOrder());
                qvo.setStepNumber(q.getStepNumber());
                qvo.setDefaultValue(q.getDefaultValue());
                qvo.setValidationRule(q.getValidationRule());
                qvo.setStatus(q.getStatus());
                
                // 解析JSON配置
                try {
                    if (q.getConfig() != null && !q.getConfig().isEmpty()) {
                        JsonNode configNode = objectMapper.readTree(q.getConfig());
                        qvo.setConfig(configNode);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                
                return qvo;
            }).collect(Collectors.toList());
            
            vo.setQuestions(questionVOs);
            
            return Result.success(vo);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("获取问卷失败: " + e.getMessage());
        }
    }
}
