package com.yupi.springbootinit.model.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 对话会话
 *
 * @author cxw
 */
@Data
public class ChatSession implements Serializable {

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 用户ID（可选，用于未来关联用户）
     */
    private Long userId;

    /**
     * 会话标题（根据第一条消息自动生成）
     */
    private String title;

    /**
     * 对话消息列表（最多保留10条：5轮对话）
     */
    private List<ChatMessage> messages;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 最后更新时间
     */
    private Date updateTime;

    private static final long serialVersionUID = 1L;

    public ChatSession() {
        this.messages = new ArrayList<>();
        this.createTime = new Date();
        this.updateTime = new Date();
    }

    public ChatSession(String sessionId) {
        this();
        this.sessionId = sessionId;
    }

    /**
     * 添加消息到会话
     * 保持最多10条消息（5轮对话）
     */
    public void addMessage(ChatMessage message) {
        if (this.messages == null) {
            this.messages = new ArrayList<>();
        }

        this.messages.add(message);

        // 保持最多10条消息（5轮对话）
        while (this.messages.size() > 10) {
            this.messages.remove(0);
        }

        this.updateTime = new Date();

        // 自动生成标题（使用第一条用户消息）
        if (this.title == null && "user".equals(message.getRole())) {
            this.title = message.getContent().length() > 20
                ? message.getContent().substring(0, 20) + "..."
                : message.getContent();
        }
    }
}
