package com.botter.agent.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * AI 助手健康数据查询工具
 * 通过调用 data 服务内部接口，让 AI 能查询当前用户的健康数据
 */
@Slf4j
@Component
public class HealthDataTools {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${internal.data-service-url:http://localhost:10003}")
    private String dataServiceUrl;

    public HealthDataTools(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Tool(description = "查询用户最新的个人健康数据，包含身高、体重、BMI、血压、血糖、吸烟饮酒情况、运动睡眠等生活习惯数据")
    public String getLatestHealthData(Long userId) {
        try {
            String url = dataServiceUrl + "/internal/personal/latest?userId=" + userId;
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path("data");
            if (data.isNull() || data.isMissingNode()) {
                return "用户暂无健康数据记录";
            }
            return formatHealthData(data);
        } catch (Exception e) {
            log.error("查询健康数据失败 userId={}", userId, e);
            return "暂时无法获取健康数据";
        }
    }

    @Tool(description = "查询用户最新的体检报告，包含血常规、血脂、血糖、肝肾功能、血压等体检指标")
    public String getLatestCheckupReport(Long userId) {
        try {
            String url = dataServiceUrl + "/internal/checkup/latest?userId=" + userId;
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path("data");
            if (data.isNull() || data.isMissingNode()) {
                return "用户暂无体检报告记录";
            }
            return formatCheckupData(data);
        } catch (Exception e) {
            log.error("查询体检报告失败 userId={}", userId, e);
            return "暂时无法获取体检报告";
        }
    }

    @Tool(description = "查询用户最新的寿命预测结果，包含预测寿命、健康评分、风险因素和健康建议")
    public String getLatestPrediction(Long userId) {
        try {
            String url = dataServiceUrl + "/internal/prediction/latest?userId=" + userId;
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path("data");
            if (data.isNull() || data.isMissingNode()) {
                return "用户暂无预测记录，建议先完成寿命预测问卷";
            }
            return formatPredictionData(data);
        } catch (Exception e) {
            log.error("查询预测记录失败 userId={}", userId, e);
            return "暂时无法获取预测记录";
        }
    }

    @Tool(description = "查询用户近期健康数据趋势，了解健康指标的变化情况")
    public String getHealthTrend(Long userId) {
        try {
            String url = dataServiceUrl + "/internal/personal/trend?userId=" + userId + "&days=90";
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path("data");
            if (data.isNull() || data.isMissingNode() || !data.isArray() || data.size() == 0) {
                return "近90天暂无健康数据记录";
            }
            StringBuilder sb = new StringBuilder("近90天健康数据趋势（共" + data.size() + "条记录）：\n");
            int count = Math.min(data.size(), 5);
            for (int i = 0; i < count; i++) {
                JsonNode item = data.get(i);
                sb.append("- ").append(item.path("recordDate").asText("")).append("：");
                appendIfNotNull(sb, "BMI", item.path("bmi"));
                appendIfNotNull(sb, "血压", item.path("systolicPressure").asText("") + "/" + item.path("diastolicPressure").asText("") + "mmHg");
                appendIfNotNull(sb, "体重", item.path("weight"));
                sb.append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("查询健康趋势失败 userId={}", userId, e);
            return "暂时无法获取健康趋势数据";
        }
    }

    @Tool(description = "查询当前用户的所有健康建议、生活方式指南及健康改善计划。当用户询问“目前的计划”或“我的建议”时使用。")
    public String getHealthPlans(Long userId) {
        try {
            String url = dataServiceUrl + "/internal/plan/list?userId=" + userId;
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path("data");
            if (data.isNull() || data.isMissingNode() || !data.isArray() || data.size() == 0) {
                return "您目前暂无正在执行的健康计划（数据库查询结果为空）。您可以现在就请我为您生成一份个性化的健康饮食或运动计划。";
            }
            
            StringBuilder sb = new StringBuilder("\n| 计划标题 | 内容描述 | 状态 |\n");
            sb.append("| :--- | :--- | :--- |\n");
            for (JsonNode item : data) {
                String title = item.path("title").asText("");
                String desc = item.path("description").asText("");
                int status = item.path("status").asInt(0);
                String statusStr = status == 1 ? "✅ 已完结" : "⏳ 进行中";
                sb.append("| ").append(title).append(" | ").append(desc).append(" | ").append(statusStr).append(" |\n");
            }
            sb.append("\n");
            return sb.toString();
        } catch (Exception e) {
            log.error("查询健康计划失败 userId={}", userId, e);
            return "暂时无法获取健康计划";
        }
    }

    // ========== 格式化方法 ==========

    private String formatHealthData(JsonNode d) {
        StringBuilder sb = new StringBuilder("用户最新健康数据：\n");
        appendIfNotNull(sb, "记录日期", d.path("recordDate"));
        appendIfNotNull(sb, "身高", d.path("height"), "cm");
        appendIfNotNull(sb, "体重", d.path("weight"), "kg");
        appendIfNotNull(sb, "BMI", d.path("bmi"));
        appendIfNotNull(sb, "腰围", d.path("waistCircumference"), "cm");
        appendIfNotNull(sb, "收缩压", d.path("systolicPressure"), "mmHg");
        appendIfNotNull(sb, "舒张压", d.path("diastolicPressure"), "mmHg");
        appendIfNotNull(sb, "心率", d.path("heartRate"), "次/分");
        appendIfNotNull(sb, "血糖", d.path("bloodSugar"), "mmol/L");
        appendIfNotNull(sb, "吸烟", d.path("smoking").asInt(0) == 1 ? "是" : "否");
        if (d.path("smoking").asInt(0) == 1) {
            appendIfNotNull(sb, "吸烟年数", d.path("smokingYears"), "年");
        }
        appendIfNotNull(sb, "饮酒", d.path("drinking").asInt(0) == 1 ? "是" : "否");
        appendIfNotNull(sb, "运动频率", d.path("exerciseFrequency"));
        appendIfNotNull(sb, "睡眠时长", d.path("sleepHours"), "小时");
        appendIfNotNull(sb, "睡眠质量", d.path("sleepQuality"));
        appendIfNotNull(sb, "压力水平", d.path("stressLevel"), "/100");
        appendIfNotNull(sb, "慢性病", d.path("chronicDiseases"));
        appendIfNotNull(sb, "家族病史", d.path("familyHistory"));
        return sb.toString();
    }

    private String formatCheckupData(JsonNode d) {
        StringBuilder sb = new StringBuilder("用户最新体检报告：\n");
        appendIfNotNull(sb, "体检日期", d.path("checkupDate"));
        appendIfNotNull(sb, "体检机构", d.path("checkupInstitution"));
        appendIfNotNull(sb, "身高", d.path("height"), "cm");
        appendIfNotNull(sb, "体重", d.path("weight"), "kg");
        appendIfNotNull(sb, "BMI", d.path("bmi"));
        appendIfNotNull(sb, "收缩压", d.path("systolicPressure"), "mmHg");
        appendIfNotNull(sb, "舒张压", d.path("diastolicPressure"), "mmHg");
        appendIfNotNull(sb, "总胆固醇", d.path("totalCholesterol"), "mmol/L");
        appendIfNotNull(sb, "甘油三酯", d.path("triglyceride"), "mmol/L");
        appendIfNotNull(sb, "高密度脂蛋白", d.path("hdlCholesterol"), "mmol/L");
        appendIfNotNull(sb, "低密度脂蛋白", d.path("ldlCholesterol"), "mmol/L");
        appendIfNotNull(sb, "空腹血糖", d.path("fastingBloodSugar"), "mmol/L");
        appendIfNotNull(sb, "糖化血红蛋白", d.path("hba1c"), "%");
        appendIfNotNull(sb, "谷丙转氨酶", d.path("alt"), "U/L");
        appendIfNotNull(sb, "谷草转氨酶", d.path("ast"), "U/L");
        appendIfNotNull(sb, "肌酐", d.path("creatinine"), "μmol/L");
        appendIfNotNull(sb, "尿酸", d.path("uricAcid"), "μmol/L");
        appendIfNotNull(sb, "健康评分", d.path("healthScore"));
        appendIfNotNull(sb, "风险等级", d.path("riskLevel"));
        appendIfNotNull(sb, "医生建议", d.path("doctorAdvice"));
        return sb.toString();
    }

    private String formatPredictionData(JsonNode d) {
        StringBuilder sb = new StringBuilder("用户最新寿命预测结果：\n");
        appendIfNotNull(sb, "预测时间", d.path("createdAt"));
        appendIfNotNull(sb, "预测寿命", d.path("predictedLifespan"), "岁");
        appendIfNotNull(sb, "置信度", d.path("confidence"));
        appendIfNotNull(sb, "健康评分", d.path("healthScore"), "/100");
        appendIfNotNull(sb, "年龄组", d.path("ageGroup"));
        appendIfNotNull(sb, "风险等级", d.path("riskLevel"));
        appendIfNotNull(sb, "参数完整度", d.path("paramsCompleteness"));
        String riskFactors = d.path("riskFactors").asText("");
        if (!riskFactors.isEmpty() && !riskFactors.equals("null")) {
            sb.append("- 风险因素：").append(riskFactors).append("\n");
        }
        String suggestions = d.path("suggestions").asText("");
        if (!suggestions.isEmpty() && !suggestions.equals("null")) {
            sb.append("- 健康建议：").append(suggestions).append("\n");
        }
        return sb.toString();
    }

    private void appendIfNotNull(StringBuilder sb, String label, JsonNode node) {
        if (node != null && !node.isNull() && !node.isMissingNode()) {
            String val = node.asText("").trim();
            if (!val.isEmpty() && !val.equals("null")) {
                sb.append("- ").append(label).append("：").append(val).append("\n");
            }
        }
    }

    private void appendIfNotNull(StringBuilder sb, String label, JsonNode node, String unit) {
        if (node != null && !node.isNull() && !node.isMissingNode()) {
            String val = node.asText("").trim();
            if (!val.isEmpty() && !val.equals("null")) {
                sb.append("- ").append(label).append("：").append(val).append(unit).append("\n");
            }
        }
    }

    private void appendIfNotNull(StringBuilder sb, String label, String value) {
        if (value != null && !value.trim().isEmpty()) {
            sb.append("- ").append(label).append("：").append(value).append("\n");
        }
    }

    private void appendIfNotNull(StringBuilder sb, String label, String value, String unit) {
        if (value != null && !value.trim().isEmpty()) {
            sb.append("- ").append(label).append("：").append(value).append(unit).append("\n");
        }
    }
}
