//package com.yupi.springbootinit.service;
//
//import com.yupi.springbootinit.exception.BusinessException;
//import com.yupi.springbootinit.model.dto.ai.AiChatRequest;
//import com.yupi.springbootinit.model.dto.ai.AiChatResponse;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import jakarta.annotation.Resource;
//
//import static org.junit.jupiter.api.Assertions.*;
//
///**
// * AI厨房助手服务测试
// *
// * @author cxw
// */
//@SpringBootTest
//@Slf4j
//class AiKitchenAssistantServiceTest {
//
//    @Resource
//    private AiKitchenAssistantService aiKitchenAssistantService;
//
//    @Test
//    void testChatNormal() {
//        // 测试正常对话
//        AiChatRequest request = new AiChatRequest();
//        request.setQuestion("炒青菜用大火还是小火？");
//
//        AiChatResponse response = aiKitchenAssistantService.chat(request);
//
//        assertNotNull(response);
//        assertNotNull(response.getAnswer());
//        assertFalse(response.getAnswer().isEmpty());
//        assertNotNull(response.getSessionId());
//        assertNotNull(response.getResponseTime());
//        assertNotNull(response.getFromCache());
//
//        log.info("AI回答: {}", response.getAnswer());
//        log.info("会话ID: {}", response.getSessionId());
//        log.info("响应时间: {}ms", response.getResponseTime());
//        log.info("是否来自缓存: {}", response.getFromCache());
//    }
//
//    @Test
//    void testChatWithContext() {
//        // 测试带上下文的对话
//        AiChatRequest request = new AiChatRequest();
//        request.setQuestion("需要腌制多久？");
//        request.setContext("我正在准备宫保鸡丁，现在要处理鸡肉");
//
//        AiChatResponse response = aiKitchenAssistantService.chat(request);
//
//        assertNotNull(response);
//        assertNotNull(response.getAnswer());
//        log.info("带上下文的AI回答: {}", response.getAnswer());
//    }
//
//    @Test
//    void testChatMultiTurn() {
//        // 测试多轮对话
//        AiChatRequest request1 = new AiChatRequest();
//        request1.setQuestion("如何判断鱼是否煎好了？");
//
//        // 第一轮对话
//        AiChatResponse response1 = aiKitchenAssistantService.chat(request1);
//        assertNotNull(response1.getSessionId());
//        String sessionId = response1.getSessionId();
//        log.info("第一轮回答: {}", response1.getAnswer());
//
//        // 第二轮对话（继续上一轮会话）
//        AiChatRequest request2 = new AiChatRequest();
//        request2.setQuestion("那鱼煎多久比较合适？");
//        request2.setSessionId(sessionId);
//
//        AiChatResponse response2 = aiKitchenAssistantService.chat(request2);
//        assertEquals(sessionId, response2.getSessionId());
//        log.info("第二轮回答: {}", response2.getAnswer());
//    }
//
//    @Test
//    void testChatEmptyQuestion() {
//        // 测试空问题
//        AiChatRequest request = new AiChatRequest();
//        request.setQuestion("");
//
//        assertThrows(BusinessException.class, () -> {
//            aiKitchenAssistantService.chat(request);
//        });
//    }
//
//    @Test
//    void testChatTooLongQuestion() {
//        // 测试超长问题
//        AiChatRequest request = new AiChatRequest();
//        request.setQuestion("a".repeat(501));
//
//        assertThrows(BusinessException.class, () -> {
//            aiKitchenAssistantService.chat(request);
//        });
//    }
//
//    @Test
//    void testMultipleQuestions() {
//        // 测试多个不同的烹饪问题
//        String[] questions = {
//                "怎么切肉丝才能切得细？",
//                "炖汤需要多长时间？",
//                "如何让米饭更香？",
//                "炒菜时什么时候放盐最好？"
//        };
//
//        for (String question : questions) {
//            AiChatRequest request = new AiChatRequest();
//            request.setQuestion(question);
//
//            AiChatResponse response = aiKitchenAssistantService.chat(request);
//            assertNotNull(response);
//            assertNotNull(response.getAnswer());
//            log.info("问题: {} | 回答: {}", question, response.getAnswer());
//        }
//    }
//}
