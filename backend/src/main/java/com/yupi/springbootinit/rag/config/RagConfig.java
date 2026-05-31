package com.yupi.springbootinit.rag.config;

import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * RAG 配置类
 * 配置 PGVector 数据源和相关参数
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "rag")
public class RagConfig {

    /**
     * RAG 功能开关
     */
    private boolean enabled = false;

    /**
     * 向量数据库配置
     */
    private VectorDbConfig vectorDb = new VectorDbConfig();

    /**
     * Embedding 配置
     */
    private EmbeddingConfig embedding = new EmbeddingConfig();

    /**
     * 搜索配置
     */
    private SearchConfig search = new SearchConfig();

    @Data
    public static class VectorDbConfig {
        private String url = "jdbc:postgresql://localhost:5432/chefs_way_vectors";
        private String username;
        private String password = "";
    }

    @Data
    public static class EmbeddingConfig {
        private String model = "text-embedding-v2";
        private int dimension = 1536;
    }

    @Data
    public static class SearchConfig {
        private int topK = 5;
        private double minScore = 0.7;
    }

    /**
     * PGVector 数据源
     * 仅当 rag.enabled=true 时创建
     */
    @Bean(name = "pgvectorDataSource")
    @ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
    public DataSource pgvectorDataSource() {
        log.info("初始化 PGVector 数据源: {}", vectorDb.getUrl());
        
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(vectorDb.getUrl());
        dataSource.setUsername(vectorDb.getUsername());
        dataSource.setPassword(vectorDb.getPassword());
        dataSource.setDriverClassName("org.postgresql.Driver");
        
        // 连接池配置
        dataSource.setMaximumPoolSize(5);
        dataSource.setMinimumIdle(1);
        dataSource.setConnectionTimeout(30000);
        dataSource.setIdleTimeout(600000);
        dataSource.setMaxLifetime(1800000);
        dataSource.setPoolName("pgvector-pool");
        
        return dataSource;
    }

    /**
     * PGVector JdbcTemplate
     */
    @Bean(name = "pgvectorJdbcTemplate")
    @ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
    public JdbcTemplate pgvectorJdbcTemplate(@Qualifier("pgvectorDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * PGVector 事务管理器
     */
    @Bean(name = "pgvectorTransactionManager")
    @ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
    public PlatformTransactionManager pgvectorTransactionManager(@Qualifier("pgvectorDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
