//package com.yupi.springbootinit.service.impl;
//
//import cn.hutool.core.util.StrUtil;
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.yupi.springbootinit.model.entity.ChatMessage;
//import com.yupi.springbootinit.model.entity.ChatSession;
//import com.yupi.springbootinit.service.ChatSessionService;
//import jakarta.annotation.Resource;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.stereotype.Service;
//
//import java.util.*;
//import java.util.concurrent.TimeUnit;
//import java.util.stream.Collectors;
//
///**
// * 对话会话管理服务实现
// *
// * @author cxw
// */
//@Service
//@Slf4j
//public class ChatSessionServiceImpl implements ChatSessionService {
//
//    @Resource
//    private StringRedisTemplate stringRedisTemplate;
//
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    /**
//     * Redis key 前缀
//     */
//    private static final String SESSION_KEY_PREFIX = "ai:chat:session:";
//
//    /**
//     * 会话列表 key（存储所有会话ID）
//     */
//    private static final String SESSION_LIST_KEY = "ai:chat:sessions";
//
//    /**
//     * 会话过期时间（30分钟）
//     */
//    private static final long SESSION_TTL = 30;
//
//    @Override
//    public String generateSessionId() {
//        return UUID.randomUUID().toString().replace("-", "");
//    }
//
//    @Override
//    public ChatSession getOrCreateSession(String sessionId) {
//        if (StrUtil.isBlank(sessionId)) {
//            // 创建新会话
//            sessionId = generateSessionId();
//            ChatSession session = new ChatSession(sessionId);
//            saveSession(session);
//            return session;
//        }
//
//        ChatSession session = getSession(sessionId);
//        if (session == null) {
//            // 会话不存在，创建新会话
//            session = new ChatSession(sessionId);
//            saveSession(session);
//        }
//        return session;
//    }
//
//    @Override
//    public ChatSession getSession(String sessionId) {
//        if (StrUtil.isBlank(sessionId)) {
//            return null;
//        }
//
//        try {
//            String key = SESSION_KEY_PREFIX + sessionId;
//            String json = stringRedisTemplate.opsForValue().get(key);
//            if (StrUtil.isBlank(json)) {
//                return null;
//            }
//            return objectMapper.readValue(json, ChatSession.class);
//        } catch (Exception e) {
//            log.error("获取会话失败, sessionId: {}", sessionId, e);
//            return null;
//        }
//    }
//
//    @Override
//    public void saveSession(ChatSession session) {
//        if (session == null || StrUtil.isBlank(session.getSessionId())) {
//            return;
//        }
//
//        try {
//            String key = SESSION_KEY_PREFIX + session.getSessionId();
//            String json = objectMapper.writeValueAsString(session);
//
//            // 保存会话数据
//            stringRedisTemplate.opsForValue().set(key, json, SESSION_TTL, TimeUnit.MINUTES);
//
//            // 将会话ID添加到列表中（用于查询最近会话）
//            // 使用 sorted set，score 为更新时间戳
//            stringRedisTemplate.opsForZSet().add(
//                SESSION_LIST_KEY,
//                session.getSessionId(),
//                session.getUpdateTime().getTime()
//            );
//
//            log.debug("保存会话成功, sessionId: {}", session.getSessionId());
//        } catch (Exception e) {
//            log.error("保存会话失败, sessionId: {}", session.getSessionId(), e);
//        }
//    }
//
//    @Override
//    public void addMessage(String sessionId, ChatMessage message) {
//        ChatSession session = getOrCreateSession(sessionId);
//        session.addMessage(message);
//        saveSession(session);
//    }
//
//    @Override
//    public List<ChatMessage> getSessionHistory(String sessionId) {
//        ChatSession session = getSession(sessionId);
//        if (session == null || session.getMessages() == null) {
//            return new ArrayList<>();
//        }
//        return session.getMessages();
//    }
//
//    @Override
//    public void clearSession(String sessionId) {
//        if (StrUtil.isBlank(sessionId)) {
//            return;
//        }
//
//        ChatSession session = getSession(sessionId);
//        if (session != null) {
//            session.setMessages(new ArrayList<>());
//            session.setUpdateTime(new Date());
//            saveSession(session);
//            log.info("清空会话成功, sessionId: {}", sessionId);
//        }
//    }
//
//    @Override
//    public void deleteSession(String sessionId) {
//        if (StrUtil.isBlank(sessionId)) {
//            return;
//        }
//
//        String key = SESSION_KEY_PREFIX + sessionId;
//        stringRedisTemplate.delete(key);
//
//        // 从会话列表中移除
//        stringRedisTemplate.opsForZSet().remove(SESSION_LIST_KEY, sessionId);
//
//        log.info("删除会话成功, sessionId: {}", sessionId);
//    }
//
//    @Override
//    public List<ChatSession> getRecentSessions(Long userId, int limit) {
//        // TODO: 未来可根据 userId 筛选
//        return getRecentSessions(limit);
//    }
//
//    @Override
//    public List<ChatSession> getRecentSessions(int limit) {
//        try {
//            // 从 sorted set 获取最近的会话ID（按时间戳倒序）
//            Set<String> sessionIds = stringRedisTemplate.opsForZSet()
//                .reverseRange(SESSION_LIST_KEY, 0, limit - 1);
//
//            if (sessionIds == null || sessionIds.isEmpty()) {
//                return new ArrayList<>();
//            }
//
//            // 获取每个会话的详细信息
//            List<ChatSession> sessions = new ArrayList<>();
//            for (String sessionId : sessionIds) {
//                ChatSession session = getSession(sessionId);
//                if (session != null) {
//                    sessions.add(session);
//                } else {
//                    // 会话已过期，从列表中移除
//                    stringRedisTemplate.opsForZSet().remove(SESSION_LIST_KEY, sessionId);
//                }
//            }
//
//            return sessions;
//        } catch (Exception e) {
//            log.error("获取最近会话列表失败", e);
//            return new ArrayList<>();
//        }
//    }
//}
