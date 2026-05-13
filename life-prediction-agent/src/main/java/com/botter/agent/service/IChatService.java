package com.botter.agent.service;

import com.botter.agent.entity.ChatSessionEntity;
import com.botter.agent.entity.ChatMessageEntity;
import com.mybatisflex.core.service.IService;
import java.util.List;

public interface IChatService extends IService<ChatSessionEntity> {
    
    // 会话相关
    List<ChatSessionEntity> getSessionsByUserId(Long userId);
    ChatSessionEntity getOrCreateSession(String sessionId, Long userId, String title);
    boolean deleteSession(String sessionId);
    boolean updateTitle(String sessionId, String title);

    // 消息相关
    List<ChatMessageEntity> getMessagesBySessionId(String sessionId);
    boolean saveMessage(String sessionId, String role, String content);
}
