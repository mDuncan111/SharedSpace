package coms309.sharedspace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

@Configuration
public class WebSocketConfig {

    /**
     * This bean is required to scan and register @ServerEndpoint annotated classes
     * Used for raw WebSocket endpoints like ChatWebSocketServer and NotificationWebSocketServer
     */
    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }
}
