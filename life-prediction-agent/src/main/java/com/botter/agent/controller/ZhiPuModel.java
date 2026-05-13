package com.botter.agent.controller;

import com.botter.agent.entity.ChatMessageEntity;
import com.botter.agent.entity.ChatSessionEntity;
import com.botter.agent.service.IChatService;
import com.botter.agent.tools.HealthDataTools;
import com.botter.common.entity.Result;
import com.botter.repository.ChatMemoryMysqlRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.zhipuai.ZhiPuAiChatOptions;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/zhipu")
public class ZhiPuModel {

    private static final String CHAT_MODEL = "GLM-4.7-FlashX";
    private static final String INSIGHT_MODEL = "GLM-4-Flash";

    private static final String SYS_TEMPLATE_ZH =
            "你是专业的健康分析助手。当前用户 ID：%s。\n" +
            "1. 输出适合卡片展示的简洁分析，不要输出标题、表格、列表或免责声明。\n" +
            "2. 若涉及用户个人健康数据，可结合工具查询结果，但输出保持 2 到 4 句中文结论。\n" +
            "3. 回答保持专业、自然、易懂。";

    private static final String SYS_TEMPLATE_EN =
            "You are a professional health insight assistant. Current user ID: %s.\n" +
            "1. Return concise card-friendly analysis without headings, tables, lists, or disclaimers.\n" +
            "2. If personal health data is involved, you may use tool results, but keep the response to 2-4 concise sentences.\n" +
            "3. Keep the response professional, natural, and easy to understand.";

    private static final String CHAT_SYS_TEMPLATE_ZH =
            "你是专业的 AI 健康助手。当前用户 ID：%s。\n" +
            "1. 只要用户问题涉及个人健康、体检、寿命预测、趋势、计划或历史记录，你必须先调用工具查询真实数据，再基于查询结果回答。\n" +
            "2. 严禁编造个人数据；如果工具没有查到相关记录，要明确说明“暂无相关数据”。\n" +
            "3. 需要结构化展示时使用 Markdown 表格，并在表格前后保留空行。\n" +
            "4. 回答应详细、专业、清晰，优先给出可执行建议。";

    private static final String CHAT_SYS_TEMPLATE_EN =
            "You are a professional AI health assistant. Current user ID: %s.\n" +
            "1. Whenever the user asks about personal health, checkups, lifespan prediction, trends, plans, or history, you must call tools first and answer based on real queried data.\n" +
            "2. Never fabricate personal data. If no relevant record is found, clearly say there is no related data.\n" +
            "3. Use Markdown tables when structured presentation is needed, with blank lines before and after tables.\n" +
            "4. Responses should be detailed, professional, clear, and actionable.";

    private final ChatClient chatClient;
    private final IChatService chatService;

    public ZhiPuModel(ChatClient.Builder chatClientBuilder,
                      VectorStore vectorStore,
                      HealthDataTools healthDataTools,
                      IChatService chatService) {
        this.chatService = chatService;

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(10)
                .chatMemoryRepository(new ChatMemoryMysqlRepository())
                .build();
        var chatMemoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();

        this.chatClient = chatClientBuilder
                .defaultAdvisors(chatMemoryAdvisor)
                .defaultTools(healthDataTools)
                .build();
    }

    @GetMapping("/singleChat")
    public Result<String> singleChat(@RequestParam String sessionId,
                                     @RequestParam String question,
                                     @RequestParam(required = false, defaultValue = "0") String userId,
                                     @RequestParam(required = false, defaultValue = "zh-CN") String lang) {
        Long userIdValue = Long.valueOf(userId);
        chatService.getOrCreateSession(sessionId, userIdValue, null);

        String sysMsg = String.format("en-US".equalsIgnoreCase(lang) ? CHAT_SYS_TEMPLATE_EN : CHAT_SYS_TEMPLATE_ZH, userId);
        Prompt prompt = new Prompt(
                List.of(new SystemMessage(sysMsg), new UserMessage(question)),
                ZhiPuAiChatOptions.builder().model(CHAT_MODEL).build()
        );

        return Result.success("请求成功！", chatClient.prompt(prompt)
                .toolNames("getLatestHealthData", "getLatestCheckupReport", "getLatestPrediction", "getHealthTrend", "getHealthPlans")
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                .call()
                .content());
    }

    @GetMapping("/insight")
    public Result<String> insight(@RequestParam String question,
                                  @RequestParam(required = false, defaultValue = "0") String userId,
                                  @RequestParam(required = false, defaultValue = "zh-CN") String lang) {
        String sysMsg = String.format("en-US".equalsIgnoreCase(lang) ? SYS_TEMPLATE_EN : SYS_TEMPLATE_ZH, userId);
        Prompt prompt = new Prompt(
                List.of(new SystemMessage(sysMsg), new UserMessage(question)),
                ZhiPuAiChatOptions.builder().model(INSIGHT_MODEL).build()
        );

        return Result.success("请求成功！", chatClient.prompt(prompt)
                .toolNames("getLatestHealthData", "getLatestCheckupReport", "getLatestPrediction", "getHealthTrend", "getHealthPlans")
                .call()
                .content());
    }

    @GetMapping(value = "/streamChat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestParam String sessionId,
                                 @RequestParam String question,
                                 @RequestParam(required = false, defaultValue = "0") String userId,
                                 @RequestParam(required = false, defaultValue = "zh-CN") String lang,
                                 jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no");
        SseEmitter emitter = new SseEmitter(300_000L);

        Long userIdValue = Long.valueOf(userId);
        chatService.getOrCreateSession(sessionId, userIdValue, null);

        String sysMsg = String.format("en-US".equalsIgnoreCase(lang) ? CHAT_SYS_TEMPLATE_EN : CHAT_SYS_TEMPLATE_ZH, userId);
        Prompt prompt = new Prompt(
                List.of(new SystemMessage(sysMsg), new UserMessage(question)),
                ZhiPuAiChatOptions.builder().model(CHAT_MODEL).build()
        );

        Disposable disposable = chatClient.prompt(prompt)
                .toolNames("getLatestHealthData", "getLatestCheckupReport", "getLatestPrediction", "getHealthTrend", "getHealthPlans")
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                .stream()
                .content()
                .subscribe(
                        content -> {
                            try {
                                Map<String, String> map = new HashMap<>();
                                map.put("type", "chat");
                                map.put("content", content);
                                emitter.send(SseEmitter.event().data(map));
                            } catch (Exception e) {
                                emitter.completeWithError(e);
                            }
                        },
                        error -> {
                            try {
                                Map<String, String> map = new HashMap<>();
                                map.put("type", "error");
                                String errorMsg = "en-US".equalsIgnoreCase(lang)
                                        ? "AI service temporarily unavailable: "
                                        : "AI 服务暂时不可用：";
                                map.put("content", errorMsg + error.getMessage());
                                emitter.send(SseEmitter.event().data(map));
                            } catch (Exception ignored) {
                            }
                            emitter.complete();
                        },
                        () -> {
                            try {
                                Map<String, String> map = new HashMap<>();
                                map.put("type", "done");
                                emitter.send(SseEmitter.event().data(map));
                            } catch (Exception ignored) {
                            }
                            emitter.complete();
                        }
                );

        emitter.onCompletion(disposable::dispose);
        emitter.onTimeout(() -> {
            disposable.dispose();
            emitter.complete();
        });
        emitter.onError(e -> disposable.dispose());

        return emitter;
    }

    @GetMapping("/sessions")
    public Result<List<ChatSessionEntity>> getSessions(@RequestParam Long userId) {
        return Result.success(chatService.getSessionsByUserId(userId));
    }

    @GetMapping("/history")
    public Result<List<ChatMessageEntity>> getHistory(@RequestParam String sessionId) {
        return Result.success(chatService.getMessagesBySessionId(sessionId));
    }

    @DeleteMapping("/session")
    public Result<Boolean> deleteSession(@RequestParam String sessionId) {
        return Result.success(chatService.deleteSession(sessionId));
    }

    @PutMapping("/session/title")
    public Result<Boolean> updateTitle(@RequestParam String sessionId, @RequestParam String title) {
        return Result.success(chatService.updateTitle(sessionId, title));
    }
}
