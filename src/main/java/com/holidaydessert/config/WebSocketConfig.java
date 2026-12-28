package com.holidaydessert.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import com.holidaydessert.constant.AllowedOrigin;
import com.holidaydessert.constant.FrontSession;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	// 與 CorsConfig 共用 app.cors.allowed-origins
	@Value("${app.cors.allowed-origins:}")
	private String[] extraAllowedOrigins;

	@Override
	public void configureMessageBroker(MessageBrokerRegistry config) {
		// /topic：聊天室廣播；/queue：個人訊息（例如 /user/queue/errors 錯誤通知）
		config.enableSimpleBroker("/topic", "/queue");
		config.setApplicationDestinationPrefixes("/app");
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws-chat")
        .setAllowedOrigins(AllowedOrigin.withExtra(extraAllowedOrigins).toArray(new String[0])) // 安全起見 明確指定來源 
        // .setAllowedOriginPatterns("*")
        // 帶入登入狀態，收到訊息時才能確認發送者的身分
        .addInterceptors(new HttpSessionHandshakeInterceptor(List.of(FrontSession.MEMBER_ID, "employeeSession")))
        .withSockJS();
	}
	
}