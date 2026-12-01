package com.texos.texos_backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketSubscriptionAuthorizationInterceptor subscriptionAuthorizationInterceptor;

    @Value("${app.frontend-origin}")
    private String frontendOrigin;

    @Value("${app.customer-base-url:}")
    private String customerBaseUrl;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {

        config.enableSimpleBroker("/topic");

        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(subscriptionAuthorizationInterceptor);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {

        Set<String> origins = new LinkedHashSet<>();
        addOrigins(origins, frontendOrigin);
        addOrigins(origins, customerBaseUrl);
        registry.addEndpoint("/ws")
                .addInterceptors(
                        new HttpSessionHandshakeInterceptor(),
                        new OwnerJwtCookieHandshakeInterceptor())
                .setAllowedOrigins(origins.toArray(String[]::new));
    }

    private static void addOrigins(Set<String> origins, String configuredOrigins) {
        if (configuredOrigins == null || configuredOrigins.isBlank()) {
            return;
        }
        for (String value : configuredOrigins.split(",")) {
            URI uri = URI.create(value.trim());
            if (("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null) {
                String origin = uri.getScheme().toLowerCase() + "://" + uri.getHost().toLowerCase();
                if (uri.getPort() >= 0) {
                    origin += ":" + uri.getPort();
                }
                origins.add(origin);
            }
        }
    }
}