package com.holidaydessert.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.holidaydessert.constant.AllowedOrigin;

@Configuration
public class CorsConfig {

    // 額外允許的前端來源，例如 https://anthonyfufu.github.io（逗號分隔，未設定時為空）
    @Value("${app.cors.allowed-origins:}")
    private String[] extraAllowedOrigins;

    // 改為 CorsConfigurationSource bean，讓 Spring Security 的 .cors() 在認證之前處理 CORS
    // 原本的 CorsFilter bean 執行順序在 Spring Security 之後，導致 redirect 時沒有 CORS header
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(AllowedOrigin.withExtra(extraAllowedOrigins));
        config.setAllowCredentials(true);
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.addExposedHeader("*");

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

}
