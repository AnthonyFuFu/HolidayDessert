package com.holidaydessert.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holidaydessert.interceptors.AdminAuthInterceptor;
import com.holidaydessert.interceptors.LogInterceptor;
import com.holidaydessert.service.AuthorityService;

@Configuration
public class InterceptorConfig implements WebMvcConfigurer {

	private final String[] excludePath = {"/static/**","/user/login", "/swagger-ui.html",
			"/swagger-resources/**", "/asserts/**", "/webjars/**"};

	@Bean
	LogInterceptor logInterceptor() {
		return new LogInterceptor();
	}
	
	@Autowired
	private AuthorityService authorityService;

	@Autowired
	private ObjectMapper objectMapper;

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new AdminAuthInterceptor(authorityService, objectMapper)).addPathPatterns("/admin/**");
		registry.addInterceptor(logInterceptor())
				.addPathPatterns("/**") // 其他街口token驗證
				.excludePathPatterns(excludePath); // 所有用戶都放行
	}
	
}