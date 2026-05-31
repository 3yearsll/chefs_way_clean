//package com.yupi.springbootinit.config;
//
//import lombok.Data;
//import org.springframework.boot.context.properties.ConfigurationProperties;
//import org.springframework.context.annotation.Configuration;
//
///**
// * AI厨房助手配置
// *
// * @author cxw
// */
//@Configuration
//@ConfigurationProperties(prefix = "ai.kitchen")
//@Data
//public class AiKitchenConfig {
//
//    /**
//     * 缓存TTL（秒）
//     */
//    private Integer cacheTtl = 3600;
//
//    /**
//     * 超时时间（毫秒）
//     */
//    private Integer timeout = 15000;
//
//    /**
//     * 限流配置
//     */
//    private RateLimit rateLimit = new RateLimit();
//
//    @Data
//    public static class RateLimit {
//        /**
//         * 每分钟请求次数
//         */
//        private Integer perMinute = 3;
//
//        /**
//         * 每小时请求次数
//         */
//        private Integer perHour = 60;
//    }
//}
