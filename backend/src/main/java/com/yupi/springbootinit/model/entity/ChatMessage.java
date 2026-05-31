package com.yupi.springbootinit.model.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 对话消息
 *
 * @author cxw
 */
@Data
public class ChatMessage implements Serializable {

    /**
     * 角色：user(用户) 或 assistant(AI助手)
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 时间戳
     */
    private Long timestamp;

    private static final long serialVersionUID = 1L;

    public ChatMessage() {
    }

    public ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }
}
