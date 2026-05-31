package com.yupi.springbootinit.config;

import com.yupi.springbootinit.interceptor.JwtAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.annotation.Resource;

/**
 * Web配置类
 * 配置拦截器等
 *
 * @author cxw
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Resource
    private JwtAuthInterceptor jwtAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 暂时禁用JWT拦截器，等缓存服务配置完成后再启用
        // registry.addInterceptor(jwtAuthInterceptor)
        //         .addPathPatterns("/**")
        //         .excludePathPatterns(
        //                 "/user/register",
        //                 "/user/login",
        //                 "/user/login/wx_open",
        //                 "/doc.html",
        //                 "/swagger-ui/**",
        //                 "/swagger-resources/**",
        //                 "/v2/api-docs",
        //                 "/v3/api-docs",
        //                 "/webjars/**",
        //                 "/favicon.ico",
        //                 "/error"
        //         );
    }
}