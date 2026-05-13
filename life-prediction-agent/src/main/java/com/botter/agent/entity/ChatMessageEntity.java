package com.botter.agent.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;
import java.util.Date;

@Data
@Table("sys_chat_message")
public class ChatMessageEntity {
    @Id(keyType = KeyType.Auto)
    private Long id;
    private String sessionId;
    private String role;
    private String content;
    private Date createTime;
}
