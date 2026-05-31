//package com.yupi.springbootinit.service;
//
//import com.yupi.springbootinit.model.entity.ChatMessage;
//import com.yupi.springbootinit.model.entity.ChatSession;
//
//import java.util.List;
//
///**
// * 对话会话管理服务
// *
// * @author cxw
// */
//public interface ChatSessionService {
//
//    /**
//     * 生成新的会话ID
//     *
//     * @return 会话ID
//     */
//    String generateSessionId();
//
//    /**
//     * 获取或创建会话
//     *
//     * @param sessionId 会话ID，为空则创建新会话
//     * @return 会话对象
//     */
//    ChatSession getOrCreateSession(String sessionId);
//
//    /**
//     * 获取会话
//     *
//     * @param sessionId 会话ID
//     * @return 会话对象，不存在返回null
//     */
//    ChatSession getSession(String sessionId);
//
//    /**
//     * 保存会话
//     *
//     * @param session 会话对象
//     */
//    void saveSession(ChatSession session);
//
//    /**
//     * 添加消息到会话
//     *
//     * @param sessionId 会话ID
//     * @param message   消息对象
//     */
//    void addMessage(String sessionId, ChatMessage message);
//
//    /**
//     * 获取会话历史消息
//     *
//     * @param sessionId 会话ID
//     * @return 消息列表
//     */
//    List<ChatMessage> getSessionHistory(String sessionId);
//
//    /**
//     * 清空会话
//     *
//     * @param sessionId 会话ID
//     */
//    void clearSession(String sessionId);
//
//    /**
//     * 删除会话
//     *
//     * @param sessionId 会话ID
//     */
//    void deleteSession(String sessionId);
//
//    /**
//     * 获取用户最近的会话列表
//     *
//     * @param userId 用户ID
//     * @param limit  限制数量
//     * @return 会话列表
//     */
//    List<ChatSession> getRecentSessions(Long userId, int limit);
//
//    /**
//     * 获取全局最近的会话列表（用于未登录用户）
//     *
//     * @param limit 限制数量
//     * @return 会话列表
//     */
//    List<ChatSession> getRecentSessions(int limit);
//}
