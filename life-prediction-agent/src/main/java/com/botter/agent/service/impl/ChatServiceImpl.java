package com.botter.agent.service.impl;

import com.botter.agent.entity.ChatMessageEntity;
import com.botter.agent.entity.ChatSessionEntity;
import com.botter.agent.mapper.ChatMessageMapper;
import com.botter.agent.mapper.ChatSessionMapper;
import com.botter.agent.service.IChatService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.util.Date;
import java.util.List;

@Service
public class ChatServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSessionEntity> implements IChatService {

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Override
    public List<ChatSessionEntity> getSessionsByUserId(Long userId) {
        return list(QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("update_time", false)
        );
    }

    @Override
    public ChatSessionEntity getOrCreateSession(String sessionId, Long userId, String title) {
        ChatSessionEntity session = getOne(QueryWrapper.create().where("session_id = ?", sessionId));
        if (session == null) {
            session = new ChatSessionEntity();
            session.setSessionId(sessionId);
            session.setUserId(userId);
            session.setTitle(title != null ? title : "新对话");
            session.setDeleted(0);
            session.setCreateTime(new Date());
            session.setUpdateTime(new Date());
            save(session);
        }
        return session;
    }

    @Override
    public boolean deleteSession(String sessionId) {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setDeleted(1);
        return update(session, QueryWrapper.create().where("session_id = ?", sessionId));
    }

    @Override
    public boolean updateTitle(String sessionId, String title) {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setTitle(title);
        return update(session, QueryWrapper.create().where("session_id = ?", sessionId));
    }

    @Override
    public List<ChatMessageEntity> getMessagesBySessionId(String sessionId) {
        return chatMessageMapper.selectListByQuery(QueryWrapper.create()
                .where("session_id = ?", sessionId)
                .orderBy("create_time", true)
        );
    }

    @Override
    public boolean saveMessage(String sessionId, String role, String content) {
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setCreateTime(new Date());
        return chatMessageMapper.insert(message) > 0;
    }
}
