package com.yupi.springbootinit.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;


@Configuration
public class AIConfig {

    @Bean
    ChatMemory chatMemory(){
        return new InMemoryChatMemory();
    }

    /**
     * 用于对话的chat client
     * 注意：不再使用 defaultSystem，改为在 Service 层动态控制
     */
    @Bean
    @Qualifier("cookingAssistantChatClient")
    ChatClient cookingAssistantChatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultAdvisors(new MessageChatMemoryAdvisor(chatMemory))
                .build();
    }
    
    /**
     * 提供 System Prompt 的 Bean
     */
    @Bean
    @Qualifier("cookAssistantSystemPrompt")
    public String cookAssistantSystemPrompt(@Value("classpath:prompts/CookAssistant.st") Resource systemPromptResource) {
        return readSpringResource(systemPromptResource);
    }

    /**
     * 用于步骤优化的client（使用指定的模型）
     */
    @Bean
    @Qualifier("workflowChatClient")
    public ChatClient workflowChatClient(ChatClient.Builder builder) {
        // 使用默认的 MiniMax 配置
        return builder.build();
    }
    
    /**
     * 提供步骤优化 System Prompt 的 Bean（简化版，减少 Token 消耗）
     */
    @Bean
    @Qualifier("workflowSystemPrompt")
    public String workflowSystemPrompt(@Value("classpath:prompts/WorkflowOptimize.st") Resource systemPromptResource) {
        return readSpringResource(systemPromptResource);
    }

    /**
     * 用于菜单规划的 ChatClient
     */
    @Bean
    @Qualifier("menuPlannerChatClient")
    public ChatClient menuPlannerChatClient(ChatClient.Builder builder) {
        // 菜单规划不需要记忆上下文
        return builder.build();
    }

    /**
     * 提供菜单推荐 System Prompt 的 Bean
     */
    @Bean
    @Qualifier("menuSuggestSystemPrompt")
    public String menuSuggestSystemPrompt(@Value("classpath:prompts/MenuSuggest.st") Resource systemPromptResource) {
        return readSpringResource(systemPromptResource);
    }


    private String readSpringResource(Resource resource) {
        try {

            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load prompt resource: " + resource, e);
        }
    }
}
