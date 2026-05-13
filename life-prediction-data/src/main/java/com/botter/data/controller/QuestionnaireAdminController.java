package com.botter.data.controller;

import com.botter.common.entity.Result;
import com.botter.data.entity.QuestionnaireQuestionEntity;
import com.botter.data.mapper.QuestionnaireQuestionMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 问卷管理控制器（管理员）
 */
@RestController
@RequestMapping("/api/v1/admin/questionnaire")
@RequiredArgsConstructor
@Slf4j
public class QuestionnaireAdminController {
    
    private final QuestionnaireQuestionMapper questionMapper;
    
    /**
     * 获取问卷的所有题目
     */
    @GetMapping("/{questionnaireId}/questions")
    public Result<List<QuestionnaireQuestionEntity>> getQuestions(@PathVariable Long questionnaireId) {
        try {
            List<QuestionnaireQuestionEntity> questions = questionMapper.selectListByQuery(
                    QueryWrapper.create()
                            .where("questionnaire_id = ?", questionnaireId)
                            .orderBy("sort_order ASC")
            );
            return Result.success(questions);
        } catch (Exception e) {
            log.error("查询题目失败", e);
            return Result.fail("查询失败，请稍后重试");
        }
    }
    
    /**
     * 新增题目
     */
    @PostMapping("/question")
    @Transactional
    public Result<QuestionnaireQuestionEntity> addQuestion(@RequestBody QuestionnaireQuestionEntity question) {
        try {
            // 如果没有指定排序，自动设置为最后
            if (question.getSortOrder() == null || question.getSortOrder() == 0) {
                QuestionnaireQuestionEntity maxOrderQuestion = questionMapper.selectOneByQuery(
                        QueryWrapper.create()
                                .select("MAX(sort_order) as sort_order")
                                .where("questionnaire_id = ?", question.getQuestionnaireId())
                );
                Integer maxOrder = maxOrderQuestion != null ? maxOrderQuestion.getSortOrder() : null;
                question.setSortOrder(maxOrder == null ? 1 : maxOrder + 1);
            }
            
            question.setCreateTime(LocalDateTime.now());
            question.setUpdateTime(LocalDateTime.now());
            questionMapper.insert(question);
            return Result.success(question);
        } catch (Exception e) {
            log.error("新增题目失败", e);
            return Result.fail("新增失败，请稍后重试");
        }
    }
    
    /**
     * 更新题目
     */
    @PutMapping("/question/{id}")
    @Transactional
    public Result<Void> updateQuestion(@PathVariable Long id, @RequestBody QuestionnaireQuestionEntity question) {
        try {
            question.setId(id);
            question.setUpdateTime(LocalDateTime.now());
            questionMapper.update(question);
            return Result.success();
        } catch (Exception e) {
            log.error("更新题目失败, id={}", id, e);
            return Result.fail("更新失败，请稍后重试");
        }
    }
    
    /**
     * 删除题目
     */
    @DeleteMapping("/question/{id}")
    @Transactional
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        try {
            questionMapper.deleteById(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除题目失败, id={}", id, e);
            return Result.fail("删除失败，请稍后重试");
        }
    }
    
    /**
     * 批量更新题目排序
     */
    @PutMapping("/questions/reorder")
    @Transactional
    public Result<Void> reorderQuestions(@RequestBody List<Map<String, Object>> orders) {
        try {
            for (Map<String, Object> order : orders) {
                Long id = Long.valueOf(order.get("id").toString());
                Integer sortOrder = Integer.valueOf(order.get("sortOrder").toString());
                
                QuestionnaireQuestionEntity question = new QuestionnaireQuestionEntity();
                question.setId(id);
                question.setSortOrder(sortOrder);
                questionMapper.update(question);
            }
            return Result.success();
        } catch (Exception e) {
            log.error("调整题目顺序失败", e);
            return Result.fail("调整顺序失败，请稍后重试");
        }
    }
}
