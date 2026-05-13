package com.botter.repository;

import com.botter.agent.entity.ChatMessageEntity;
import com.botter.agent.service.IChatService;
import com.botter.common.utils.SpringContextUtils;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @Description message存储Mysql数据库实现
 */
public class ChatMemoryMysqlRepository implements ChatMemoryRepository {

    private IChatService chatService;

    private IChatService getChatService() {
        if (chatService == null) {
            chatService = SpringContextUtils.getBean(IChatService.class);
        }
        return chatService;
    }

    @Override
    public List<String> findConversationIds() {
        // 返回所有正在进行的会话ID (暂不常用)
        return List.of();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        // 仅查询最近的 10 条消息作为上下文
        List<ChatMessageEntity> entities = getChatService().getMessagesBySessionId(conversationId);
        int size = entities.size();
        int limit = 10;
        List<ChatMessageEntity> lastTen = size > limit ? entities.subList(size - limit, size) : entities;
        
        return lastTen.stream().map(e -> {
            if ("user".equalsIgnoreCase(e.getRole())) {
                return new UserMessage(e.getContent());
            } else {
                return new AssistantMessage(e.getContent());
            }
        }).collect(Collectors.toList());
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }

        // 获取数据库中已有的消息记录
        List<ChatMessageEntity> existing = getChatService().getMessagesBySessionId(conversationId);
        
        // 只有当传入的消息列表比现有记录多时，才需要保存新消息
        // 通常情形下，Spring AI 在对话中会通过 addMessage 触发 saveAll，
        // 传入的是当前 Window 的全量列表。我们的逻辑是只追加新出现的最后一条（或多条）。
        for (int i = 0; i < messages.size(); i++) {
            Message msg = messages.get(i);
            String role = msg.getMessageType() == MessageType.USER ? "user" : "assistant";
            String content = msg.getText();

            // 检查该消息是否已存在（通过简单的顺序内容比对，或者根据业务逻辑优化）
            // 在对话流中，通常是最后一条是新的
            boolean isNew = true;
            for (ChatMessageEntity e : existing) {
                if (e.getRole().equalsIgnoreCase(role) && e.getContent().equals(content)) {
                    isNew = false;
                    break;
                }
            }

            if (isNew) {
                getChatService().saveMessage(conversationId, role, content);
            }
        }
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        getChatService().deleteSession(conversationId);
    }
}
