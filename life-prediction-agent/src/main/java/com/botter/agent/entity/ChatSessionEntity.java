package com.botter.agent.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;
import java.util.Date;

@Data
@Table("sys_chat_session")
public class ChatSessionEntity {
    @Id(keyType = KeyType.Auto)
    private Long id;
    private String sessionId;
    private Long userId;
    private String title;
    private Integer deleted;
    private Date createTime;
    private Date updateTime;
}
