package com.example.streaming.config;

import com.example.streaming.handler.AudioTranscriptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Maps the WebSocket handler to a specific URL path.
        // allowedOrigins("*") is used for development ease; restrict in production.
        registry.addHandler(new AudioTranscriptionHandler(), "/ws/transcribe")
                .setAllowedOrigins("*");
    }
}